package es.ua.eps.canny;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Log;
import android.util.Size;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;

import org.opencv.android.OpenCVLoader;
import org.opencv.android.Utils;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.Scalar;
import org.opencv.imgproc.Imgproc;

import java.nio.ByteBuffer;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends ComponentActivity {

    private PreviewView previewView;
    private ImageView imageViewEdges;
    private TextView txtFPS;

    private boolean cannyEnabled = true;
    private int blurValue = 5;
    private double edgeValue = 80.0;
    private int apertureValue = 3;

    private long lastFrameTime = 0;
    private int frameCount = 0;
    private int fps = 0;

    private final ExecutorService cameraExecutor = Executors.newSingleThreadExecutor();

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) startCamera();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Inicialización optimizada de OpenCV
        if (!OpenCVLoader.initLocal()) {
            Log.e("OpenCV", "No se pudo cargar la librería localmente");
        }

        setContentView(R.layout.activity_main);

        previewView = findViewById(R.id.previewView);
        imageViewEdges = findViewById(R.id.imageViewEdges);
        txtFPS = findViewById(R.id.txtFPS);
        Button btnToggle = findViewById(R.id.btnToggle);
        SeekBar seekBlur = findViewById(R.id.seekBlur);
        SeekBar seekEdge = findViewById(R.id.seekEdge);
        SeekBar seekGradient = findViewById(R.id.seekGradient);

        // Control Start / Stop
        btnToggle.setOnClickListener(v -> {
            cannyEnabled = !cannyEnabled;
            btnToggle.setText(cannyEnabled ? "Stop" : "Start");
            if (!cannyEnabled) {
                imageViewEdges.setImageBitmap(null);
            }
        });

        // Configuración de Sliders
        seekBlur.setOnSeekBarChangeListener(new SimpleSeekBarListener(progress -> {
            blurValue = Math.max(1, (progress % 2 == 0) ? progress + 1 : progress);
        }));

        seekEdge.setOnSeekBarChangeListener(new SimpleSeekBarListener(progress -> {
            edgeValue = (double) progress;
        }));

        seekGradient.setOnSeekBarChangeListener(new SimpleSeekBarListener(progress -> {
            // El valor de apertureSize en Canny solo puede ser 3, 5 o 7
            if (progress == 0) apertureValue = 3;
            else if (progress == 1) apertureValue = 5;
            else apertureValue = 7;
        }));

        checkPermissions();
    }

    private void checkPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setTargetResolution(new Size(640, 480))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                        .build();

                imageAnalysis.setAnalyzer(cameraExecutor, this::processImage);
                CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalysis);

            } catch (ExecutionException | InterruptedException e) {
                e.printStackTrace();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    // --- PROCESAMIENTO OPTIMIZADO CON OPENCV NATIVO ---
    private void processImage(@NonNull ImageProxy imageProxy) {
        // Cálculo de FPS
        frameCount++;
        long currentTime = System.currentTimeMillis();
        if (lastFrameTime == 0) lastFrameTime = currentTime;
        if (currentTime - lastFrameTime >= 1000) {
            fps = frameCount;
            frameCount = 0;
            lastFrameTime = currentTime;
            runOnUiThread(() -> txtFPS.setText("FPS: " + fps));
        }

        if (!cannyEnabled) {
            imageProxy.close();
            return;
        }

        // Obtener canal Y (escala de grises) de CameraX
        ByteBuffer buffer = imageProxy.getPlanes()[0].getBuffer();
        byte[] data = new byte[buffer.remaining()];
        buffer.get(data);

        Mat matGray = new Mat(imageProxy.getHeight(), imageProxy.getWidth(), CvType.CV_8UC1);
        matGray.put(0, 0, data);

        Mat processed = new Mat();

        // Blur Gaussiano
        Imgproc.GaussianBlur(matGray, processed, new org.opencv.core.Size(blurValue, blurValue), 0);

        //  Algoritmo Canny
        Imgproc.Canny(processed, processed, edgeValue, edgeValue * 3, apertureValue, false);

        // Creamos una imagen RGBA negra/transparente
        Mat colorEdges = new Mat(processed.size(), CvType.CV_8UC4, new Scalar(0, 0, 0, 0));

        // Aplicamos el color VERDE (R:0, G:255, B:0, A:255) SOLO donde Canny detectó bordes
        // Usamos 'processed' como máscara.
        colorEdges.setTo(new Scalar(0, 255, 0, 255), processed);

        // Convertir a Bitmap para mostrar en ImageView
        Bitmap bitmap = Bitmap.createBitmap(colorEdges.cols(), colorEdges.rows(), Bitmap.Config.ARGB_8888);
        Utils.matToBitmap(colorEdges, bitmap);

        runOnUiThread(() -> {
            imageViewEdges.setRotation(90f);
            imageViewEdges.setImageBitmap(bitmap);
        });

        // Liberación de memoria nativa
        matGray.release();
        processed.release();
        colorEdges.release();
        imageProxy.close();
    }

    private interface OnProgressUpdate {
        void onUpdate(int progress);
    }

    private static class SimpleSeekBarListener implements SeekBar.OnSeekBarChangeListener {
        private final OnProgressUpdate callback;
        public SimpleSeekBarListener(OnProgressUpdate callback) { this.callback = callback; }
        @Override
        public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
            callback.onUpdate(progress);
        }
        @Override public void onStartTrackingTouch(SeekBar seekBar) {}
        @Override public void onStopTrackingTouch(SeekBar seekBar) {}
    }
}