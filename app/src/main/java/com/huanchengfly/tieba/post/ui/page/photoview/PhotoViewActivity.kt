package com.huanchengfly.tieba.post.ui.page.photoview

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.ui.util.fastAny
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MimeTypes
import androidx.recyclerview.widget.RecyclerView
import coil3.imageLoader
import com.github.iielse.imageviewer.ImageViewerDialogFragment
import com.github.iielse.imageviewer.core.Components
import com.github.iielse.imageviewer.core.OverlayCustomizer
import com.github.iielse.imageviewer.core.Transformer
import com.github.iielse.imageviewer.core.ViewerCallback
import com.github.iielse.imageviewer.utils.Config
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectIn
import com.huanchengfly.tieba.post.components.viewer.SimpleImageLoader
import com.huanchengfly.tieba.post.core.common.ktx.unsafeLazy
import com.huanchengfly.tieba.post.core.data.model.PhotoViewData
import com.huanchengfly.tieba.post.core.data.model.PicItem
import com.huanchengfly.tieba.post.core.media.util.ImageDownloadUtil
import com.huanchengfly.tieba.post.core.network.exception.getErrorMessage
import com.huanchengfly.tieba.post.core.ui.util.getParcelableExtraCompat
import com.huanchengfly.tieba.post.core.ui.util.goToActivityDebounced
import com.huanchengfly.tieba.post.core.ui.util.queryPhotoEditors
import com.huanchengfly.tieba.post.core.ui.util.toShareIntent
import com.huanchengfly.tieba.post.core.ui.util.toastShort
import com.huanchengfly.tieba.post.utils.ImageUtil
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class PhotoViewActivity : AppCompatActivity(), OverlayCustomizer, ViewerCallback {

    private val viewModel: PhotoViewViewModel by viewModels()

    private val fragmentManager: FragmentManager by lazy { supportFragmentManager }

    private var threadId: Long = -1L

    private val overlayCustomizer: PhotoViewOverlayCustomizer by lazy {
        PhotoViewOverlayCustomizer(
            uiStateFlow = viewModel.state,
            onEdit = ::onEditImage.takeIf { isPhotoEditorInstalled() },
            onDownload = viewModel::onDownloadImage,
            onShare = ::onShareImage,
            onOpenThread = ::onOpenThread.takeIf { threadId > 0 },
            onBackPressed = onBackPressedDispatcher::onBackPressed
        )
    }

    private val isReduceMotion: Boolean
        get() = runCatching {
            Settings.Global.getFloat(
                contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)

    private fun applyPhotoEnterTransition() {
        val enterAnim = if (isReduceMotion) R.anim.anim_fade_in else R.anim.m3e_photo_enter
        val exitAnim = R.anim.m3e_photo_bg_hold
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, enterAnim, exitAnim)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(enterAnim, exitAnim)
        }
    }

    private fun applyPhotoExitTransition() {
        val enterAnim = R.anim.m3e_photo_bg_hold
        val exitAnim = if (isReduceMotion) R.anim.anim_fade_out else R.anim.m3e_photo_exit
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, enterAnim, exitAnim)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(enterAnim, exitAnim)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        applyPhotoEnterTransition()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_photo_view)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val data: PhotoViewData = intent.getParcelableExtraCompat(EXTRA_PHOTO_VIEW_DATA)!!
        threadId = data.data?.threadId ?: -1L

        viewModel.initData(data)
        viewModel.state.collectIn(this) { uiState ->
            when {
                uiState.error != null -> {
                    Toast.makeText(application, uiState.error.getErrorMessage(), Toast.LENGTH_LONG).show()
                    finish()
                    return@collectIn
                }

                uiState.data.isEmpty() -> return@collectIn

                fragmentManager.findFragmentById(android.R.id.content) != null -> return@collectIn
            }

            // Use window background
            Config.VIEWER_BACKGROUND_COLOR = android.graphics.Color.TRANSPARENT
            Config.SWIPE_DISMISS = false

            if (Components.working) Components.release()
            Components.initialize(
                imageLoader = SimpleImageLoader(
                    lifecycle = lifecycle,
                    loader = imageLoader,
                    onClick = { overlayCustomizer.toggleOverlayVisibility() },
                ),
                dataProvider = viewModel,
                transformer = object : Transformer { /*** NO-OP ***/ }
            )
            Components.setViewerCallback(this)
            Components.setOverlayCustomizer(overlayCustomizer)

            supportFragmentManager.beginTransaction()
                .add(android.R.id.content, ImageViewerFragment())
                .commit()

            val indicator = findViewById<View>(android.R.id.progress) ?: return@collectIn
            (indicator.parent as ViewGroup).removeView(indicator)
        }
    }

    override fun finish() {
        super.finish()
        applyPhotoExitTransition()
    }

    override fun onDestroy() {
        if (isFinishing && Components.working) {
            Components.release()
        }
        super.onDestroy()
    }

    private fun onOpenThread(photo: PhotoViewItem) {
        if (threadId > 0 && photo.postId > 0) {
            setResult(RESULT_OK, Intent().apply {
                putExtra(EXTRA_RESULT_THREAD_ID, threadId)
                putExtra(EXTRA_RESULT_POST_ID, photo.postId)
            })
        }
        finish()
    }

    private fun onEditImage(photo: PhotoViewItem) {
        lifecycleScope.launch {
            ImageDownloadUtil.downloadForShare(application, photo.originUrl)
                .onSuccess { uri ->
                    val title = getString(R.string.title_edit_pic)
                    runCatching {
                        val chooser = uri.toPhotoEditIntent(application, title)
                        startActivity(chooser)
                    }
                    .onFailure { toastShort(it.getErrorMessage()) }
                }
                .onFailure {
                    toastShort(it.getErrorMessage())
                }
        }
    }

    private fun onShareImage(photo: PhotoViewItem) {
        lifecycleScope.launch {
            toastShort(R.string.toast_preparing_share_pic)
            ImageDownloadUtil.downloadForShare(application, photo.originUrl)
                .onSuccess { uri ->
                    val message = getString(R.string.title_share_pic)
                    runCatching {
                        val intent = uri.toShareIntent(application, MimeTypes.IMAGE_JPEG, message)
                        startActivity(intent)
                    }
                    .onFailure { toastShort(it.getErrorMessage()) }
                }
                .onFailure {
                    toastShort(it.getErrorMessage())
                }
        }
    }

    override fun onPageSelected(position: Int, viewHolder: RecyclerView.ViewHolder) {
        overlayCustomizer.onPageSelected(position)
    }

    companion object {

        /**
         * Intent Extra: [PhotoViewData] data.
         *
         * @since 4.0.0 Dev 12
         * */
        const val EXTRA_PHOTO_VIEW_DATA = "photo_view_data"

        private const val EXTRA_RESULT_THREAD_ID = "photo_view_tid"
        private const val EXTRA_RESULT_POST_ID = "photo_view_pid"

        data class ThreadDestination(
            val threadId: Long,
            val postId: Long,
        )

        class ThreadPhotoViewContract: ActivityResultContract<PhotoViewData, ThreadDestination?>() {
            override fun createIntent(context: Context, input: PhotoViewData): Intent {
                return Intent(context, PhotoViewActivity::class.java).apply {
                    putExtra(EXTRA_PHOTO_VIEW_DATA, input)
                }
            }

            override fun parseResult(resultCode: Int, intent: Intent?): ThreadDestination? {
                return if (resultCode == RESULT_OK) {
                    val threadId = intent!!.getLongExtra(EXTRA_RESULT_THREAD_ID, 0)
                    val postId = intent.getLongExtra(EXTRA_RESULT_POST_ID, 0)
                    ThreadDestination(threadId, postId)
                } else {
                    null
                }
            }
        }

        fun launchSinglePhoto(context: Context, url: String) {
            if (url.isNotEmpty() && url.isNotBlank()) {
                val picItem = PicItem(picId = ImageUtil.getPicId(url), picIndex = 1, url)
                val data = PhotoViewData(data = null, picItems = listOf(picItem))
                context.goToActivityDebounced<PhotoViewActivity> {
                    putExtra(EXTRA_PHOTO_VIEW_DATA, data)
                }
            } else {
                context.toastShort(R.string.desc_image_empty_url)
            }
        }

        private val ExcludedPhotoEditors: List<String> by unsafeLazy {
            listOf(
                "com.google.android.apps.photos", // Google Photos editor
                "com.google.android.markup" // Google Pixel Photo editor
            )
        }

        private fun Context.isPhotoEditorInstalled(): Boolean {
            return queryPhotoEditors().fastAny { it.packageName !in ExcludedPhotoEditors }
        }

        private fun Uri.toPhotoEditIntent(context: Context, title: String): Intent {
            val editIntent = Intent(Intent.ACTION_EDIT).apply {
                setDataAndType(this@toPhotoEditIntent, "image/*")
                flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            }
            val chooserIntent = Intent.createChooser(editIntent, title)
            val excludedEditors = context.queryPhotoEditors().filter { it.packageName in ExcludedPhotoEditors }
            if (excludedEditors.isNotEmpty()) {
                chooserIntent.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, excludedEditors.toTypedArray())
            }
            return chooserIntent
        }

        class ImageViewerFragment : ImageViewerDialogFragment() {

            /**
             * Finish cleanly so PhotoViewActivity plays its M3E scale+fade exit animation
             * before releasing Components in onDestroy().
             */
            override fun onBackPressed() {
                requireActivity().finish()
            }
        }
    }
}