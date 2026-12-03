package com.one3.player

import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.interfaces.IMedia
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout

class MainActivity : AppCompatActivity() {
    private lateinit var lib: LibVLC
    private lateinit var mp: MediaPlayer
    private val list = mutableListOf<Uri>()
    private var idx = -1
    private val h = Handler(Looper.getMainLooper())
    private val speeds = floatArrayOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f, 3f)
    private var si = 2
    private var ei = -1
    private val scales = listOf("Fit" to MediaPlayer.ScaleType.SURFACE_BEST_FIT, "Fill" to MediaPlayer.ScaleType.SURFACE_FILL,
        "16:9" to MediaPlayer.ScaleType.SURFACE_16_9, "4:3" to MediaPlayer.ScaleType.SURFACE_4_3, "Original" to MediaPlayer.ScaleType.SURFACE_ORIGINAL)
    private var ai = 0
    private var fd: android.os.ParcelFileDescriptor? = null

    private val pick = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { us ->
        if (us.isNotEmpty()) {
            us.forEach { try { contentResolver.takePersistableUriPermission(it, 1) } catch (_: Exception) {} }
            val first = list.size; list.addAll(us); play(first)
        }
    }
    private val pickSub = registerForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) { mp.addSlave(IMedia.Slave.Type.Subtitle, u, true); toast("Subtitles loaded") }
    }

    private fun <T : android.view.View> v(id: Int) = findViewById<T>(id)
    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()
    private fun fmt(ms: Long): String { val s = ms / 1000; return "%d:%02d".format(s / 60, s % 60) }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setContentView(R.layout.activity_main)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        lib = LibVLC(this, arrayListOf("--no-drop-late-frames", "--no-skip-frames", "--audio-time-stretch"))
        mp = MediaPlayer(lib)
        mp.attachViews(v<VLCVideoLayout>(R.id.video), null, false, false)
        mp.setEventListener { e -> if (e.type == MediaPlayer.Event.EndReached) h.post { play(idx + 1) } }
        v<TextView>(R.id.ver).text = "v" + BuildConfig.VERSION_NAME
        v<Button>(R.id.open).setOnClickListener { pick.launch(arrayOf("video/*", "audio/*", "application/octet-stream")) }
        v<Button>(R.id.play).setOnClickListener { if (idx < 0) v<Button>(R.id.open).performClick() else if (mp.isPlaying) mp.pause() else mp.play() }
        v<Button>(R.id.prev).setOnClickListener { if (mp.time > 3000) mp.setTime(0L) else play(idx - 1) }
        v<Button>(R.id.next).setOnClickListener { play(idx + 1) }
        v<Button>(R.id.back).setOnClickListener { mp.setTime(maxOf(0L, mp.time - 10000L)) }
        v<Button>(R.id.fwd).setOnClickListener { mp.setTime(mp.time + 10000L) }
        v<Button>(R.id.speed).setOnClickListener { si = (si + 1) % speeds.size; mp.setRate(speeds[si]); v<Button>(R.id.speed).text = "${speeds[si]}x" }
        v<Button>(R.id.aspect).setOnClickListener { ai = (ai + 1) % scales.size; mp.setVideoScale(scales[ai].second); v<Button>(R.id.aspect).text = scales[ai].first }
        v<Button>(R.id.sub).setOnClickListener { pickSub.launch(arrayOf("*/*")) }
        v<Button>(R.id.eq).setOnClickListener {
            val n = MediaPlayer.Equalizer.getPresetCount()
            ei = if (ei + 1 >= n) -1 else ei + 1
            if (ei < 0) { mp.setEqualizer(null); v<Button>(R.id.eq).text = "EQ: Flat" }
            else { mp.setEqualizer(MediaPlayer.Equalizer.createFromPreset(ei)); v<Button>(R.id.eq).text = "EQ: " + MediaPlayer.Equalizer.getPresetName(ei) }
        }
        v<SeekBar>(R.id.vol).setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar, p: Int, u: Boolean) { mp.setVolume(p); v<TextView>(R.id.volT).text = "Vol $p%  " }
            override fun onStartTrackingTouch(s: SeekBar) {}
            override fun onStopTrackingTouch(s: SeekBar) {}
        })
        v<SeekBar>(R.id.seek).setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar, p: Int, u: Boolean) { if (u && mp.length > 0) mp.setTime(mp.length * p / 1000L) }
            override fun onStartTrackingTouch(s: SeekBar) {}
            override fun onStopTrackingTouch(s: SeekBar) {}
        })
        h.post(object : Runnable { override fun run() {
            v<SeekBar>(R.id.seek).progress = if (mp.length > 0) (mp.time * 1000 / mp.length).toInt() else 0
            v<TextView>(R.id.time).text = fmt(mp.time) + " / " + fmt(mp.length)
            v<Button>(R.id.play).text = if (mp.isPlaying) "⏸" else "▶"
            h.postDelayed(this, 500) } })
        intent?.data?.let { list.add(it); play(0) }
    }

    private fun play(i: Int) {
        if (i < 0 || i >= list.size) return
        idx = i
        val u = list[i]
        fd?.close()
        val m = if (u.scheme == "content") { fd = contentResolver.openFileDescriptor(u, "r"); Media(lib, fd!!.fileDescriptor) } else Media(lib, u)
        m.setHWDecoderEnabled(true, false)
        mp.setMedia(m); m.release(); mp.play()
        mp.setRate(speeds[si])
        v<TextView>(R.id.title).text = u.lastPathSegment ?: "Playing"
    }

    override fun onDestroy() { super.onDestroy(); mp.stop(); mp.detachViews(); mp.release(); lib.release(); fd?.close() }
}
