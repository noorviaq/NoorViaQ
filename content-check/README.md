# NoorViaQ body-part check

`OnDeviceParts.kt` is the code the NoorViaQ Android app uses to run the
[NudeNet](https://github.com/notAI-tech/NudeNet) body-part detector on the phone, before a photo or
video is uploaded. Pictures never leave the phone for this check.

NudeNet is licensed under the GNU Affero General Public License v3.0, so this code is published
under the same license (see [LICENSE](LICENSE)).

## Model

- File: `nudenet.tflite`, inside [`assets/upload_check.zip`](../assets/upload_check.zip).
- It is `nudenet_320n_640_fp16.tflite` from
  [enaser/blurguard-models](https://huggingface.co/enaser/blurguard-models), unchanged: NudeNet 320n
  (YOLOv8n) converted to TensorFlow Lite with a fixed 640x640 input.
- SHA-256: `6235649c109030e816f30ba7ed4afab9c984dfe027d8dd78ddfc043532906e21`
- Runs with TensorFlow Lite (`org.tensorflow:tensorflow-lite`).

## What is refused

- For anyone: uncovered genitals, anus, female breast and buttocks, even when small.
- When a woman is in the picture: also an uncovered belly, armpits or chest.

The detector makes mistakes: it can miss parts that are very small, blurry or partly hidden, and
it can flag harmless pictures.
