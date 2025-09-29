# Dogs vs Cats Classifier

An Android application that uses TensorFlow Lite to classify images as either dogs or cats. The app provides real-time camera classification and image upload functionality.

## Features

- **Real-time Camera Classification**: Capture and classify images directly from the device camera
- **Image Upload**: Upload images from the device gallery for classification
- **TensorFlow Lite Integration**: Uses a pre-trained machine learning model for fast, on-device inference
- **Modern UI**: Clean and intuitive interface with camera preview and classification results
- **Permission Handling**: Properly handles camera and storage permissions for Android 13+ compatibility

## Screenshots

The app features:
- Live camera preview with classification button
- Image upload functionality with gallery picker
- Real-time classification results with confidence percentages
- Toggle between camera and uploaded image modes

## Technical Details

### Model Information
- **Model File**: `dogs_vs_cats_2.tflite`
- **Input Size**: 150x150 pixels (automatically determined from model)
- **Classes**: Dog and Cat
- **Framework**: TensorFlow Lite 2.14.0

### Architecture
- **Language**: Java
- **Minimum SDK**: API 27 (Android 8.1)
- **Target SDK**: API 36 (Android 14)
- **Camera**: CameraX library for modern camera functionality
- **ML**: TensorFlow Lite for on-device machine learning

## Installation

### Prerequisites
- Android Studio Arctic Fox or later
- Android SDK API 27 or higher
- Physical device or emulator with camera support

### Setup Steps

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd cv_part_2
   ```

2. **Open in Android Studio**
   - Launch Android Studio
   - Select "Open an existing project"
   - Navigate to the project directory

3. **Sync Project**
   - Android Studio will automatically sync Gradle dependencies
   - Wait for the sync to complete

4. **Build and Run**
   - Connect an Android device or start an emulator
   - Click the "Run" button or use `Ctrl+R` (Windows/Linux) or `Cmd+R` (Mac)

## Usage

### Camera Classification
1. Launch the app
2. Grant camera permission when prompted
3. Point the camera at a dog or cat
4. Tap "Classify Camera" to capture and classify the image
5. View the classification result with confidence percentage

### Image Upload Classification
1. Tap "Upload Image" button
2. Grant storage permission when prompted
3. Select an image from your gallery
4. The app will automatically classify the uploaded image
5. Tap "Re-classify Image" to run classification again
6. Tap "Back to Camera" to return to camera mode

## Project Structure

```
app/
├── src/main/
│   ├── java/com/example/cv_part_2/
│   │   ├── MainActivity.java          # Main activity with camera and UI logic
│   │   └── DogsVsCatsClassifier.java # TensorFlow Lite classifier implementation
│   ├── assets/
│   │   ├── dogs_vs_cats_2.tflite     # Pre-trained TensorFlow Lite model
│   │   └── labels.txt                # Class labels (Cat, Dog)
│   └── res/
│       ├── layout/
│       │   └── activity_main.xml     # Main UI layout
│       └── values/
│           └── strings.xml           # String resources
└── build.gradle                      # App-level dependencies
```

## Dependencies

### Core Dependencies
- `androidx.appcompat:appcompat` - Android compatibility library
- `com.google.android.material:material` - Material Design components

### Camera Dependencies
- `androidx.camera:camera-core:1.3.1` - CameraX core functionality
- `androidx.camera:camera-camera2:1.3.1` - Camera2 API integration
- `androidx.camera:camera-lifecycle:1.3.1` - Lifecycle-aware camera
- `androidx.camera:camera-view:1.3.1` - Camera preview view

### Machine Learning Dependencies
- `org.tensorflow:tensorflow-lite:2.14.0` - TensorFlow Lite runtime
- `org.tensorflow:tensorflow-lite-gpu:2.14.0` - GPU acceleration support
- `org.tensorflow:tensorflow-lite-support:0.4.4` - TensorFlow Lite utilities

## Permissions

The app requires the following permissions:

- `CAMERA` - For camera access and image capture
- `READ_MEDIA_IMAGES` (Android 13+) - For accessing images from gallery
- `READ_EXTERNAL_STORAGE` (Android 12 and below) - For accessing images from gallery

## Model Details

### Training Data
The model was trained on a dataset of dog and cat images, preprocessed to 150x150 pixel resolution.

### Model Architecture
- Input: RGB images (150x150x3)
- Output: Binary classification (Dog/Cat) with confidence scores
- Framework: TensorFlow Lite for mobile optimization

### Performance
- Inference time: ~50-100ms on modern Android devices
- Model size: Optimized for mobile deployment
- Accuracy: Trained for general dog vs cat classification

## Troubleshooting

### Common Issues

1. **Camera Permission Denied**
   - Go to Settings > Apps > [App Name] > Permissions
   - Enable Camera permission

2. **Storage Permission Denied**
   - Go to Settings > Apps > [App Name] > Permissions
   - Enable Photos and Media permission

3. **Model Loading Error**
   - Ensure `dogs_vs_cats_2.tflite` is in the `assets` folder
   - Check that the model file is not corrupted

4. **Classification Not Working**
   - Ensure images contain clear dog or cat subjects
   - Try different lighting conditions
   - Verify the model is loaded successfully (check logs)

### Debug Information
Enable debug logging to troubleshoot issues:
```java
Log.d(TAG, "Model loaded successfully");
Log.d(TAG, "Classification result: " + result);
```

## Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add some amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## License

This project is licensed under the MIT License - see the LICENSE file for details.

## Acknowledgments

- TensorFlow Lite team for the mobile ML framework
- CameraX team for modern camera functionality
- The machine learning community for pre-trained models and datasets

## Future Enhancements

- [ ] Support for more animal classes
- [ ] Batch image processing
- [ ] Model accuracy improvements
- [ ] Offline model updates
- [ ] Custom model training interface
- [ ] Export classification results
- [ ] Dark mode support
