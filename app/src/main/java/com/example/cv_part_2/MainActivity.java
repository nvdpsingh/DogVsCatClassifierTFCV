package com.example.cv_part_2;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageFormat;
import android.graphics.Rect;
import android.graphics.YuvImage;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.concurrent.ExecutionException;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    private static final int CAMERA_PERMISSION_REQUEST_CODE = 100;
    private static final int STORAGE_PERMISSION_REQUEST_CODE = 101;
    private static final int PICK_IMAGE_REQUEST_CODE = 102;
    
    private PreviewView cameraPreview;
    private ImageView uploadedImageView;
    private Button classifyButton;
    private Button uploadButton;
    private TextView resultText;
    private DogsVsCatsClassifier classifier;
    private ImageCapture imageCapture;
    private boolean isShowingUploadedImage = false;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        initializeViews();
        initializeClassifier();
        
        if (checkCameraPermission()) {
            startCamera();
        } else {
            requestCameraPermission();
        }
        
        classifyButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isShowingUploadedImage) {
                    // Re-classify the currently displayed uploaded image
                    Bitmap currentBitmap = ((android.graphics.drawable.BitmapDrawable) uploadedImageView.getDrawable()).getBitmap();
                    if (currentBitmap != null) {
                        resultText.setText("Re-classifying image...");
                        String result = classifier.classifyImage(currentBitmap);
                        resultText.setText(result);
                    }
                } else {
                    // Capture and classify from camera
                    captureAndClassify();
                }
            }
        });
        
        uploadButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isShowingUploadedImage) {
                    // Currently showing uploaded image, go back to camera
                    showCameraPreview();
                } else {
                    // Currently showing camera, open image picker
                    openImagePicker();
                }
            }
        });
    }
    
    private void initializeViews() {
        cameraPreview = findViewById(R.id.camera_preview);
        uploadedImageView = findViewById(R.id.uploaded_image_view);
        classifyButton = findViewById(R.id.classify_button);
        uploadButton = findViewById(R.id.upload_button);
        resultText = findViewById(R.id.result_text);
    }
    
    private void initializeClassifier() {
        classifier = new DogsVsCatsClassifier(this);
    }
    
    private boolean checkCameraPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) 
                == PackageManager.PERMISSION_GRANTED;
    }
    
    private boolean checkStoragePermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) 
                    == PackageManager.PERMISSION_GRANTED;
        } else {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) 
                    == PackageManager.PERMISSION_GRANTED;
        }
    }
    
    private void requestCameraPermission() {
        ActivityCompat.requestPermissions(this, 
                new String[]{Manifest.permission.CAMERA}, 
                CAMERA_PERMISSION_REQUEST_CODE);
    }
    
    private void requestStoragePermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(this, 
                    new String[]{Manifest.permission.READ_MEDIA_IMAGES}, 
                    STORAGE_PERMISSION_REQUEST_CODE);
        } else {
            ActivityCompat.requestPermissions(this, 
                    new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, 
                    STORAGE_PERMISSION_REQUEST_CODE);
        }
    }
    
    private void openImagePicker() {
        if (!checkStoragePermission()) {
            requestStoragePermission();
            return;
        }
        
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        startActivityForResult(intent, PICK_IMAGE_REQUEST_CODE);
    }
    
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, 
                                         @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startCamera();
            } else {
                Toast.makeText(this, "Camera permission is required", Toast.LENGTH_LONG).show();
            }
        } else if (requestCode == STORAGE_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openImagePicker();
            } else {
                Toast.makeText(this, "Storage permission is required to upload images", Toast.LENGTH_LONG).show();
            }
        }
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (requestCode == PICK_IMAGE_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            Uri imageUri = data.getData();
            if (imageUri != null) {
                classifyUploadedImage(imageUri);
            }
        }
    }
    
    private void classifyUploadedImage(Uri imageUri) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(imageUri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            inputStream.close();
            
            if (bitmap != null) {
                // Show the uploaded image instead of camera feed
                showUploadedImage(bitmap);
                
                resultText.setText("Processing uploaded image...");
                String result = classifier.classifyImage(bitmap);
                resultText.setText(result);
            } else {
                resultText.setText("Failed to load image");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error processing uploaded image: " + e.getMessage());
            resultText.setText("Error processing image");
        }
    }
    
    private void showUploadedImage(Bitmap bitmap) {
        uploadedImageView.setImageBitmap(bitmap);
        uploadedImageView.setVisibility(View.VISIBLE);
        cameraPreview.setVisibility(View.GONE);
        isShowingUploadedImage = true;
        
        // Update button texts
        uploadButton.setText("Back to Camera");
        classifyButton.setText("Re-classify Image");
    }
    
    private void showCameraPreview() {
        uploadedImageView.setVisibility(View.GONE);
        cameraPreview.setVisibility(View.VISIBLE);
        isShowingUploadedImage = false;
        
        // Update button texts back to original
        uploadButton.setText(getString(R.string.upload_button));
        classifyButton.setText(getString(R.string.classify_button));
    }
    
    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = 
                ProcessCameraProvider.getInstance(this);
        
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(cameraPreview.getSurfaceProvider());
                
                imageCapture = new ImageCapture.Builder().build();
                
                CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;
                
                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageCapture);
                
            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Error starting camera: " + e.getMessage());
            }
        }, ContextCompat.getMainExecutor(this));
    }
    
    private void captureAndClassify() {
        if (imageCapture == null) {
            Toast.makeText(this, "Camera not ready", Toast.LENGTH_SHORT).show();
            return;
        }
        
        classifyButton.setEnabled(false);
        resultText.setText("Processing...");
        
        imageCapture.takePicture(ContextCompat.getMainExecutor(this),
                new ImageCapture.OnImageCapturedCallback() {
                    @Override
                    public void onCaptureSuccess(@NonNull ImageProxy image) {
                        Bitmap bitmap = imageProxyToBitmap(image);
                        String result = classifier.classifyImage(bitmap);
                        resultText.setText(result);
                        classifyButton.setEnabled(true);
                        image.close();
                    }
                    
                    @Override
                    public void onError(@NonNull ImageCaptureException exception) {
                        Log.e(TAG, "Error capturing image: " + exception.getMessage());
                        resultText.setText("Error capturing image");
                        classifyButton.setEnabled(true);
                    }
                });
    }
    
    private Bitmap imageProxyToBitmap(ImageProxy image) {
        try {
            // Get the image format
            int format = image.getFormat();
            Log.d(TAG, "Image format: " + format);
            
            if (format == ImageFormat.YUV_420_888) {
                return convertYuv420ToBitmap(image);
            } else {
                // For other formats, use the preview bitmap as fallback
                Log.w(TAG, "Unsupported image format: " + format + ", using preview bitmap");
                return cameraPreview.getBitmap();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error converting ImageProxy to Bitmap: " + e.getMessage());
            // Fallback: return a simple bitmap from camera preview
            return cameraPreview.getBitmap();
        }
    }
    
    private Bitmap convertYuv420ToBitmap(ImageProxy image) {
        ImageProxy.PlaneProxy[] planes = image.getPlanes();
        ByteBuffer yBuffer = planes[0].getBuffer();
        ByteBuffer uBuffer = planes[1].getBuffer();
        ByteBuffer vBuffer = planes[2].getBuffer();
        
        int ySize = yBuffer.remaining();
        int uSize = uBuffer.remaining();
        int vSize = vBuffer.remaining();
        
        byte[] nv21 = new byte[ySize + uSize + vSize];
        
        yBuffer.get(nv21, 0, ySize);
        vBuffer.get(nv21, ySize, vSize);
        uBuffer.get(nv21, ySize + vSize, uSize);
        
        YuvImage yuvImage = new YuvImage(nv21, ImageFormat.NV21, image.getWidth(), image.getHeight(), null);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        yuvImage.compressToJpeg(new Rect(0, 0, image.getWidth(), image.getHeight()), 50, out);
        byte[] imageBytes = out.toByteArray();
        
        return BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (classifier != null) {
            classifier.close();
        }
    }
}
