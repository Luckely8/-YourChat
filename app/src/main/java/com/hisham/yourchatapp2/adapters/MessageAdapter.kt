package com.hisham.yourchatapp2.adapters

import android.app.Dialog
import android.graphics.Color
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StrikethroughSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import android.widget.VideoView
import androidx.appcompat.app.AlertDialog
import androidx.core.graphics.toColorInt
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.material.color.MaterialColors
import com.hisham.yourchatapp2.R
import com.hisham.yourchatapp2.models.Message
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*

class MessageAdapter(
    private val messages: MutableList<Message>,
    private val currentUserId: String,
    private val onDeleteRequest: (Message, Int) -> Unit,
    private val onPinRequest: (Message, Int) -> Unit
) : RecyclerView.Adapter<MessageAdapter.MessageViewHolder>() {

    private var activePlayer: MediaPlayer? = null

    @Suppress("RedundantInitializer")
    private var lastDateLabel: String = ""

    var onEditRequest: ((Message, Int) -> Unit)? = null

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_message, parent, false)
        return MessageViewHolder(view)
    }

    override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
        val message = messages[position]
        val isSent = message.senderId == currentUserId
        val ctx = holder.itemView.context

        // Chapter Break — readable in both themes
        val dateLabel = formatChapter(message.timestamp)
        if (dateLabel != lastDateLabel) {
            lastDateLabel = dateLabel
            holder.tvChapter.visibility = View.VISIBLE
            holder.tvChapter.text = ctx.getString(R.string.chapter_format, dateLabel)

            val bg = MaterialColors.getColor(holder.tvChapter, android.R.attr.colorBackground)
            val isDarkBg = Color.red(bg) < 128 && Color.green(bg) < 128
            holder.tvChapter.setTextColor(
                if (isDarkBg) "#F5B042".toColorInt()
                else "#8A6A1F".toColorInt()
            )
        } else {
            holder.tvChapter.visibility = View.GONE
        }

        if (isSent) {
            holder.sentContainer.visibility = View.VISIBLE
            holder.receivedContainer.visibility = View.GONE
            bindSent(holder, message, position)
            holder.sentContainer.setOnLongClickListener {
                showMessageOptions(holder.itemView, message, position); true
            }
        } else {
            holder.sentContainer.visibility = View.GONE
            holder.receivedContainer.visibility = View.VISIBLE
            bindReceived(holder, message, position)
        }
    }

    private fun formatChapter(timestamp: Long): String {
        val sdf = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    private fun showMessageOptions(anchor: View, message: Message, position: Int) {
        val ctx = anchor.context
        val options = arrayOf(
            ctx.getString(R.string.option_edit_red_pen),
            ctx.getString(R.string.option_pin_choice),
            ctx.getString(R.string.option_delete)
        )
        AlertDialog.Builder(ctx)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> onEditRequest?.invoke(message, position)
                    1 -> onPinRequest(message, position)
                    2 -> onDeleteRequest(message, position)
                }
            }
            .show()
    }

    private fun bindSent(holder: MessageViewHolder, message: Message, position: Int) {
        val ctx = holder.itemView.context
        holder.tvSentMessage.visibility = if (message.text.isNotEmpty()) View.VISIBLE else View.GONE
        holder.tvSentMessage.text = message.text

        if (message.editedText.isNotEmpty()) {
            holder.tvSentRevision.visibility = View.VISIBLE
            val prefix = ctx.getString(R.string.revision_prefix, "")
            val sp = SpannableString(prefix + message.editedText)
            sp.setSpan(StrikethroughSpan(), prefix.length, sp.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            holder.tvSentRevision.text = sp
        } else {
            holder.tvSentRevision.visibility = View.GONE
        }

        if (message.imageUrl.isNotEmpty()) {
            holder.ivSentImage.visibility = View.VISIBLE
            Glide.with(ctx).load(message.imageUrl).into(holder.ivSentImage)
            holder.ivSentImage.setOnClickListener { showFullImage(holder.itemView, message.imageUrl) }
            holder.ivSentImage.setOnLongClickListener {
                showMessageOptions(holder.itemView, message, position); true
            }
        } else holder.ivSentImage.visibility = View.GONE

        if (message.videoUrl.isNotEmpty()) {
            holder.vvSentVideoContainer.visibility = View.VISIBLE
            Glide.with(ctx).load(makeVideoThumb(message.videoUrl)).into(holder.ivSentVideoThumb)
            holder.vvSentVideoContainer.setOnClickListener {
                showFullVideo(holder.itemView, message.videoUrl, message, position)
            }
            holder.vvSentVideoContainer.setOnLongClickListener {
                showMessageOptions(holder.itemView, message, position); true
            }
        } else holder.vvSentVideoContainer.visibility = View.GONE

        if (message.audioUrl.isNotEmpty()) {
            holder.llSentAudio.visibility = View.VISIBLE
            holder.llSentAudio.setOnClickListener {
                showFullAudio(holder.itemView, message.audioUrl, message, position)
            }
            holder.llSentAudio.setOnLongClickListener {
                showMessageOptions(holder.itemView, message, position); true
            }
        } else holder.llSentAudio.visibility = View.GONE
    }

    private fun bindReceived(holder: MessageViewHolder, message: Message, position: Int) {
        val ctx = holder.itemView.context
        holder.tvReceivedMessage.visibility = if (message.text.isNotEmpty()) View.VISIBLE else View.GONE
        holder.tvReceivedMessage.text = message.text

        if (message.editedText.isNotEmpty()) {
            holder.tvReceivedRevision.visibility = View.VISIBLE
            val prefix = ctx.getString(R.string.revision_prefix, "")
            val sp = SpannableString(prefix + message.editedText)
            sp.setSpan(StrikethroughSpan(), prefix.length, sp.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            holder.tvReceivedRevision.text = sp
        } else {
            holder.tvReceivedRevision.visibility = View.GONE
        }

        if (message.imageUrl.isNotEmpty()) {
            holder.ivReceivedImage.visibility = View.VISIBLE
            Glide.with(ctx).load(message.imageUrl).into(holder.ivReceivedImage)
            holder.ivReceivedImage.setOnClickListener { showFullImage(holder.itemView, message.imageUrl) }
            holder.ivReceivedImage.setOnLongClickListener {
                showMessageOptions(holder.itemView, message, position); true
            }
        } else holder.ivReceivedImage.visibility = View.GONE

        if (message.videoUrl.isNotEmpty()) {
            holder.vvReceivedVideoContainer.visibility = View.VISIBLE
            Glide.with(ctx).load(makeVideoThumb(message.videoUrl)).into(holder.ivReceivedVideoThumb)
            holder.vvReceivedVideoContainer.setOnClickListener {
                showFullVideo(holder.itemView, message.videoUrl, message, position)
            }
            holder.vvReceivedVideoContainer.setOnLongClickListener {
                showMessageOptions(holder.itemView, message, position); true
            }
        } else holder.vvReceivedVideoContainer.visibility = View.GONE

        if (message.audioUrl.isNotEmpty()) {
            holder.llReceivedAudio.visibility = View.VISIBLE
            holder.llReceivedAudio.setOnClickListener {
                showFullAudio(holder.itemView, message.audioUrl, message, position)
            }
            holder.llReceivedAudio.setOnLongClickListener {
                showMessageOptions(holder.itemView, message, position); true
            }
        } else holder.llReceivedAudio.visibility = View.GONE
    }

    private fun makeVideoThumb(videoUrl: String): String {
        return videoUrl.replace("/video/upload/", "/video/upload/so_1,w_400,h_300,c_fill/")
            .substringBeforeLast('.') + ".jpg"
    }

    private fun showFullVideo(anchor: View, videoUrl: String, message: Message, position: Int) {
        val ctx = anchor.context
        try {
            activePlayer?.let { if (it.isPlaying) it.stop(); it.release() }
        } catch (_: Exception) {}
        activePlayer = null

        val dialog = Dialog(ctx, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_video_player)
        dialog.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT
        )

        val videoView = dialog.findViewById<VideoView>(R.id.fullVideoView)
        val seekBar = dialog.findViewById<SeekBar>(R.id.videoSeekBar)
        val btnPlayPause = dialog.findViewById<Button>(R.id.btnPlayPause)
        val btnStop = dialog.findViewById<Button>(R.id.btnStop)
        val btnDelete = dialog.findViewById<Button>(R.id.btnDeleteVideo)

        videoView.setAudioFocusRequest(AudioManager.AUDIOFOCUS_NONE)

        val handler = Handler(Looper.getMainLooper())
        var isPrepared = false
        val safeName = message.key.ifEmpty { System.currentTimeMillis().toString() }
        val cacheFile = File(ctx.cacheDir, "video_$safeName.mp4")

        fun startLocalPlayback() {
            videoView.setVideoPath(cacheFile.absolutePath)
            videoView.setOnPreparedListener { mp ->
                isPrepared = true
                mp.isLooping = false
                mp.setVolume(1f, 1f)
                seekBar.max = mp.duration
                videoView.start()
                btnPlayPause.text = ctx.getString(R.string.pause)
                val runnable = object : Runnable {
                    override fun run() {
                        if (dialog.isShowing && isPrepared) {
                            try { seekBar.progress = videoView.currentPosition } catch (_: Exception) {}
                            handler.postDelayed(this, 500)
                        }
                    }
                }
                handler.post(runnable)
            }
            videoView.setOnErrorListener { _, what, extra ->
                if (dialog.isShowing) {
                    Toast.makeText(ctx, ctx.getString(R.string.video_error_format, what, extra), Toast.LENGTH_LONG).show()
                }
                true
            }
            videoView.setOnCompletionListener {
                btnPlayPause.text = ctx.getString(R.string.play)
                seekBar.progress = seekBar.max
            }
            btnPlayPause.setOnClickListener {
                if (videoView.isPlaying) {
                    videoView.pause()
                    btnPlayPause.text = ctx.getString(R.string.play)
                } else {
                    videoView.start()
                    btnPlayPause.text = ctx.getString(R.string.pause)
                }
            }
            btnStop.setOnClickListener {
                try {
                    if (videoView.isPlaying) videoView.pause()
                    videoView.seekTo(0)
                    seekBar.progress = 0
                    btnPlayPause.text = ctx.getString(R.string.play)
                } catch (_: Exception) {}
            }
            seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) try { videoView.seekTo(progress) } catch (_: Exception) {}
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        btnDelete.setOnClickListener {
            if (dialog.isShowing) dialog.dismiss()
            onDeleteRequest(message, position)
        }
        dialog.setOnDismissListener {
            handler.removeCallbacksAndMessages(null)
            try { videoView.stopPlayback() } catch (_: Exception) {}
        }
        dialog.show()

        if (cacheFile.exists() && cacheFile.length() > 0) {
            startLocalPlayback()
        } else {
            Toast.makeText(ctx, ctx.getString(R.string.downloading_video), Toast.LENGTH_SHORT).show()
            Thread {
                try {
                    val conn = URL(videoUrl).openConnection() as HttpURLConnection
                    conn.connectTimeout = 20000
                    conn.readTimeout = 20000
                    conn.connect()
                    val code = conn.responseCode
                    if (code !in 200..299) throw IOException("HTTP $code")
                    conn.inputStream.use { input -> cacheFile.outputStream().use { output -> input.copyTo(output) } }
                    handler.post { if (dialog.isShowing) startLocalPlayback() }
                } catch (e: Exception) {
                    e.printStackTrace()
                    handler.post {
                        if (!dialog.isShowing) return@post
                        Toast.makeText(ctx, ctx.getString(R.string.download_failed_format, e.message ?: ""), Toast.LENGTH_LONG).show()
                        try { dialog.dismiss() } catch (_: Exception) {}
                    }
                }
            }.start()
        }
    }

    private fun showFullAudio(anchor: View, audioUrl: String, message: Message, position: Int) {
        val ctx = anchor.context
        val dialog = Dialog(ctx, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_audio_player)
        dialog.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT
        )

        val seekBar = dialog.findViewById<SeekBar>(R.id.audioSeekBar)
        val btnPlayPause = dialog.findViewById<Button>(R.id.btnAudioPlayPause)
        val btnStop = dialog.findViewById<Button>(R.id.btnAudioStop)
        val btnDelete = dialog.findViewById<Button>(R.id.btnDeleteAudio)
        val btnClose = dialog.findViewById<Button>(R.id.btnCloseAudio)

        val player = MediaPlayer()
        try {
            player.setDataSource(audioUrl)
            player.prepare()
            player.setVolume(1f, 1f)
            seekBar.max = player.duration
            player.start()
            btnPlayPause.text = ctx.getString(R.string.pause)
        } catch (e: Exception) { e.printStackTrace() }

        val handler = Handler(Looper.getMainLooper())
        val runnable = object : Runnable {
            override fun run() {
                if (dialog.isShowing) {
                    try { seekBar.progress = player.currentPosition } catch (_: Exception) {}
                    handler.postDelayed(this, 500)
                }
            }
        }
        handler.post(runnable)

        player.setOnCompletionListener {
            btnPlayPause.text = ctx.getString(R.string.play)
            seekBar.progress = seekBar.max
        }
        btnPlayPause.setOnClickListener {
            if (player.isPlaying) {
                player.pause()
                btnPlayPause.text = ctx.getString(R.string.play)
            } else {
                player.start()
                btnPlayPause.text = ctx.getString(R.string.pause)
            }
        }
        btnStop.setOnClickListener {
            try {
                player.pause()
                player.seekTo(0)
                seekBar.progress = 0
                btnPlayPause.text = ctx.getString(R.string.play)
            } catch (_: Exception) {}
        }
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) try { player.seekTo(progress) } catch (_: Exception) {}
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        btnDelete.setOnClickListener {
            if (dialog.isShowing) dialog.dismiss()
            onDeleteRequest(message, position)
        }
        btnClose.setOnClickListener { if (dialog.isShowing) dialog.dismiss() }
        dialog.setOnDismissListener {
            handler.removeCallbacksAndMessages(null)
            try {
                if (player.isPlaying) player.stop()
                player.release()
            } catch (_: Exception) {}
            if (activePlayer === player) activePlayer = null
        }
        activePlayer = player
        dialog.show()
    }

    private fun showFullImage(anchor: View, imageUrl: String) {
        val ctx = anchor.context
        val dialog = Dialog(ctx, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val imageView = ImageView(ctx).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        Glide.with(ctx).load(imageUrl).into(imageView)
        dialog.setContentView(imageView)
        dialog.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT
        )
        imageView.setOnClickListener { if (dialog.isShowing) dialog.dismiss() }
        dialog.show()
    }

    override fun getItemCount(): Int = messages.size

    class MessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvChapter: TextView = itemView.findViewById(R.id.tvChapter)
        val sentContainer: LinearLayout = itemView.findViewById(R.id.sentContainer)
        val receivedContainer: LinearLayout = itemView.findViewById(R.id.receivedContainer)
        val tvSentMessage: TextView = itemView.findViewById(R.id.tvSentMessage)
        val tvReceivedMessage: TextView = itemView.findViewById(R.id.tvReceivedMessage)
        val tvSentRevision: TextView = itemView.findViewById(R.id.tvSentRevision)
        val tvReceivedRevision: TextView = itemView.findViewById(R.id.tvReceivedRevision)
        val ivSentImage: ImageView = itemView.findViewById(R.id.ivSentImage)
        val ivReceivedImage: ImageView = itemView.findViewById(R.id.ivReceivedImage)
        val vvSentVideoContainer: FrameLayout = itemView.findViewById(R.id.vvSentVideoContainer)
        val vvReceivedVideoContainer: FrameLayout = itemView.findViewById(R.id.vvReceivedVideoContainer)
        val ivSentVideoThumb: ImageView = itemView.findViewById(R.id.ivSentVideoThumb)
        val ivReceivedVideoThumb: ImageView = itemView.findViewById(R.id.ivReceivedVideoThumb)
        val llSentAudio: LinearLayout = itemView.findViewById(R.id.llSentAudio)
        val llReceivedAudio: LinearLayout = itemView.findViewById(R.id.llReceivedAudio)
    }
}