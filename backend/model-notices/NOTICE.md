# Optional model notices

Model files are not committed to this repository and are not included in the default Docker image. If `INCLUDE_LOCAL_MODELS=true` is explicitly set at Docker build time, the image build downloads the following pinned files and checks their SHA-256 before use:

- MODNet photographic portrait matting ONNX, revision `DavG25/modnet-pretrained-models@6563459`, SHA-256 `07c308cf0fc7e6e8b2065a12ed7fc07e1de8febb7dc7839d7b7f15dd66584df9`. The upstream Hugging Face model card declares Apache-2.0: <https://huggingface.co/DavG25/modnet-pretrained-models>.
- YuNet 2023mar ONNX, revision `opencv/opencv_zoo@d4938dfc9d4ec5d098bfa33e98b3f3345a236586`, SHA-256 `8f2383e4dd3cfbb4553ea8718107fc0423210dc964f9f4280604804ed2552fa4`. The model directory declares MIT: <https://github.com/opencv/opencv_zoo/tree/master/models/face_detection_yunet>.

The notices above describe upstream declarations; they are not a legal opinion about training-data rights or a guarantee of model accuracy. Review current upstream terms before redistribution. The application never fetches model files while processing a photo.
