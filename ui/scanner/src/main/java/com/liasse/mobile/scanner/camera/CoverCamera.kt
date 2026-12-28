package com.liasse.mobile.scanner.camera

import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.doOnLayout
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume

class CoverCamera(
    private val context: Context,
) {
    internal val imageCapture: ImageCapture = ImageCapture.Builder().build()

    fun takePhoto(
        onPhotoTaken: (File) -> Unit,
        onFailed: () -> Unit,
    ) {
        val folder = File(context.cacheDir, PHOTO_FOLDER).apply {
            deleteRecursively()
            mkdirs()
        }
        val photo = File(folder, PHOTO_NAME)
        imageCapture.takePicture(
            ImageCapture.OutputFileOptions.Builder(photo).build(),
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) = onPhotoTaken(photo)

                override fun onError(exception: ImageCaptureException) = onFailed()
            },
        )
    }

    private companion object {
        const val PHOTO_FOLDER = "cover_scan"
        const val PHOTO_NAME = "cover.jpg"
    }
}

@Composable
fun rememberCoverCamera(): CoverCamera {
    val context = LocalContext.current
    return remember(context) { CoverCamera(context) }
}

@Composable
fun CoverCameraPreview(
    camera: CoverCamera,
    onCameraUnavailable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnCameraUnavailable by rememberUpdatedState(onCameraUnavailable)

    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    LaunchedEffect(lifecycleOwner, previewView, camera) {
        val preview = Preview.Builder().build().also {
            it.surfaceProvider = previewView.surfaceProvider
        }
        var cameraProvider: ProcessCameraProvider? = null

        try {
            val provider = ProcessCameraProvider.awaitInstance(context)
            cameraProvider = provider
            previewView.awaitLayout()
            val useCases = UseCaseGroup.Builder()
                .addUseCase(preview)
                .addUseCase(camera.imageCapture)
                .apply { previewView.viewPort?.let(::setViewPort) }
                .build()
            provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, useCases)
            awaitCancellation()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            currentOnCameraUnavailable()
        } finally {
            cameraProvider?.unbind(preview, camera.imageCapture)
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier,
    )
}

private suspend fun PreviewView.awaitLayout() = suspendCancellableCoroutine { continuation ->
    doOnLayout { if (continuation.isActive) continuation.resume(Unit) }
}
