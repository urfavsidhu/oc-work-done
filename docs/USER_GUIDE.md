# User Guide

## Start

On Windows, open `Start-OC-Work-Done.cmd` from the preview folder. Wait for the browser to open at `http://127.0.0.1:8080`. Keep the launcher console open; press Ctrl+C there to shut down the local backend.

## Passport Photo workspace

1. Select a JPEG or PNG image. The preview uses the browser to display the selected file; processing requests go to the local Java backend.
2. Automatic face detection is currently unavailable. Use the manual crop controls to set and review the crop. Do not assume an automatic crop was produced.
3. The default preset is 35 × 45 mm at 300 DPI (413 × 531 output pixels).
4. Optional background replacement is available only when the MODNet model has been installed separately. Review the result and choose to keep it or restore the original crop. The model is not guaranteed to preserve all hair and shoulder edges.
5. Configure photo count and A4 layout settings, review the sheet preview, and download the generated image.

The application does not print. A4 output is a generated image preview, not a printer-calibrated result or guarantee of jurisdiction-specific photo acceptance.

## Privacy

The local backend binds to loopback. Uploaded images are processed in memory and are not intended to be sent to a cloud service. Close the launcher to stop the backend. Avoid sharing output files unless you intend to do so.
