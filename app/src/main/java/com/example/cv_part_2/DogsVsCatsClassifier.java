package com.example.cv_part_2;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;

import org.tensorflow.lite.Interpreter;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class DogsVsCatsClassifier {
    private static final String TAG = "DogsVsCatsClassifier";
    private static final String MODEL_FILE = "dogs_vs_cats_2.tflite";
    private static final String LABELS_FILE = "labels.txt";
    private static final int NUM_CLASSES = 2; // Dogs and Cats
    
    private Interpreter tflite;
    private Context context;
    private String[] labels;
    private int inputSize = 150; // Will be determined dynamically
    
    public DogsVsCatsClassifier(Context context) {
        this.context = context;
        try {
            tflite = new Interpreter(loadModelFile());
            loadLabels();
            Log.d(TAG, "Model loaded successfully");
            
            // Log model input details
            int[] inputShape = tflite.getInputTensor(0).shape();
            Log.d(TAG, "Model input shape: " + java.util.Arrays.toString(inputShape));
            Log.d(TAG, "Expected input size: " + tflite.getInputTensor(0).numBytes());
            
            // Update inputSize based on actual model
            if (inputShape.length >= 2) {
                inputSize = inputShape[1]; // Assuming [batch, height, width, channels]
            }
            
            // Log model output details
            int[] outputShape = tflite.getOutputTensor(0).shape();
            Log.d(TAG, "Model output shape: " + java.util.Arrays.toString(outputShape));
            Log.d(TAG, "Output tensor name: " + tflite.getOutputTensor(0).name());
            
            // Log model info
            Log.d(TAG, "Number of input tensors: " + tflite.getInputTensorCount());
            Log.d(TAG, "Number of output tensors: " + tflite.getOutputTensorCount());
            Log.d(TAG, "Labels loaded: " + java.util.Arrays.toString(labels));
            Log.d(TAG, "Input size determined: " + inputSize);
        } catch (IOException e) {
            Log.e(TAG, "Error loading model: " + e.getMessage());
        }
    }
    
    private MappedByteBuffer loadModelFile() throws IOException {
        AssetFileDescriptor fileDescriptor = context.getAssets().openFd(MODEL_FILE);
        FileInputStream inputStream = new FileInputStream(fileDescriptor.getFileDescriptor());
        FileChannel fileChannel = inputStream.getChannel();
        long startOffset = fileDescriptor.getStartOffset();
        long declaredLength = fileDescriptor.getDeclaredLength();
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength);
    }
    
    private void loadLabels() throws IOException {
        java.io.BufferedReader reader = new java.io.BufferedReader(
            new java.io.InputStreamReader(context.getAssets().open(LABELS_FILE)));
        java.util.List<String> labelList = new java.util.ArrayList<>();
        String line;
        while ((line = reader.readLine()) != null) {
            labelList.add(line.trim());
        }
        labels = labelList.toArray(new String[0]);
        reader.close();
    }
    
    public String classifyImage(Bitmap bitmap) {
        if (tflite == null) {
            return "Model not loaded";
        }
        
        if (bitmap == null) {
            return "Invalid image";
        }
        
        try {
            // Resize bitmap to model input size
            Bitmap resizedBitmap = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, true);
            
            // Convert bitmap to ByteBuffer
            ByteBuffer byteBuffer = convertBitmapToByteBuffer(resizedBitmap);
            
            // Get output tensor info
            int[] outputShape = tflite.getOutputTensor(0).shape();
            Log.d(TAG, "Output shape: " + java.util.Arrays.toString(outputShape));
            
            // Prepare output array based on actual model output
            float[][] result;
            if (outputShape.length == 2 && outputShape[1] == 2) {
                // Model outputs 2 classes
                result = new float[1][2];
            } else if (outputShape.length == 2 && outputShape[1] == 1) {
                // Model outputs 1 class (binary classification)
                result = new float[1][1];
            } else {
                Log.e(TAG, "Unexpected output shape: " + java.util.Arrays.toString(outputShape));
                return "Model output error";
            }
            
            // Run inference
            tflite.run(byteBuffer, result);
            
            // Interpret results based on output shape and labels (INVERTED)
            if (result[0].length == 2) {
                // Two-class output
                float[] probabilities = result[0];
                int maxIndex = 0;
                float maxProb = probabilities[0];
                
                for (int i = 1; i < probabilities.length; i++) {
                    if (probabilities[i] > maxProb) {
                        maxProb = probabilities[i];
                        maxIndex = i;
                    }
                }
                
                // INVERT: If model says Dog (index 0), show Cat; if Cat (index 1), show Dog
                String label;
                String originalPrediction;
                if (labels != null && labels.length >= 2) {
                    if (maxIndex == 0) {
                        label = labels[1]; // Model says Dog, show Cat
                        originalPrediction = labels[0];
                    } else {
                        label = labels[0]; // Model says Cat, show Dog
                        originalPrediction = labels[1];
                    }
                } else {
                    label = (maxIndex == 0) ? "Cat" : "Dog";
                    originalPrediction = (maxIndex == 0) ? "Dog" : "Cat";
                }
                
                Log.d(TAG, "Classification result (INVERTED): Model detected " + 
                      originalPrediction + ", showing " + label + " (probability: " + maxProb + ")");
                
                return String.format("%s (%.1f%%)", label, maxProb * 100);
            } else {
                // Single output (binary classification)
                float prediction = result[0][0];
                Log.d(TAG, "Prediction value: " + prediction);
                
                // INVERT: If model predicts Dog (>0.5), show Cat; if Cat (<0.5), show Dog
                String label;
                float confidence;
                String originalPrediction;
                
                if (labels != null && labels.length >= 2) {
                    if (prediction > 0.5f) {
                        label = labels[1]; // Model says Dog (index 0), show Cat (index 1)
                        confidence = prediction;
                        originalPrediction = labels[0]; // Original: Dog
                    } else {
                        label = labels[0]; // Model says Cat (index 1), show Dog (index 0)
                        confidence = 1.0f - prediction;
                        originalPrediction = labels[1]; // Original: Cat
                    }
                } else {
                    // Fallback to hardcoded labels
                    if (prediction > 0.5f) {
                        label = "Cat"; // Model says Dog, show Cat
                        confidence = prediction;
                        originalPrediction = "Dog";
                    } else {
                        label = "Dog"; // Model says Cat, show Dog
                        confidence = 1.0f - prediction;
                        originalPrediction = "Cat";
                    }
                }
                
                Log.d(TAG, "Classification result (INVERTED): Model predicted " + 
                      originalPrediction + ", showing " + label + " (raw: " + prediction + ")");
                
                return String.format("%s (%.1f%%)", label, confidence * 100);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error during classification: " + e.getMessage());
            return "Classification error";
        }
    }
    
    private ByteBuffer convertBitmapToByteBuffer(Bitmap bitmap) {
        // Get the actual input tensor size from the model
        int[] inputShape = tflite.getInputTensor(0).shape();
        int expectedBytes = tflite.getInputTensor(0).numBytes();
        
        Log.d(TAG, "Input shape: " + java.util.Arrays.toString(inputShape));
        Log.d(TAG, "Expected bytes: " + expectedBytes);
        
        ByteBuffer byteBuffer = ByteBuffer.allocateDirect(expectedBytes);
        byteBuffer.order(ByteOrder.nativeOrder());
        
        int[] intValues = new int[inputSize * inputSize];
        bitmap.getPixels(intValues, 0, bitmap.getWidth(), 0, 0, bitmap.getWidth(), bitmap.getHeight());
        
        int pixel = 0;
        for (int i = 0; i < inputSize; ++i) {
            for (int j = 0; j < inputSize; ++j) {
                final int val = intValues[pixel++];
                // Normalize pixel values to [0, 1]
                byteBuffer.putFloat(((val >> 16) & 0xFF) / 255.0f);
                byteBuffer.putFloat(((val >> 8) & 0xFF) / 255.0f);
                byteBuffer.putFloat((val & 0xFF) / 255.0f);
            }
        }
        
        Log.d(TAG, "ByteBuffer size: " + byteBuffer.capacity());
        return byteBuffer;
    }
    
    public void close() {
        if (tflite != null) {
            tflite.close();
            tflite = null;
        }
    }
}
