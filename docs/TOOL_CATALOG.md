# Dashboard Tool Catalog

## Purpose

The frontend catalog describes services for dashboard discovery. It is static, typed TypeScript data in `frontend/src/features/dashboard/toolCatalog.ts`; it is not a backend implementation registry and does not start processing.

## Fields

Each service has a stable ID, display name, short description, category, local icon key, implementation status, catalog availability, separate backend availability, optional route, searchable keywords, featured flag, and explicit sort order. Services without an implemented route are marked `planned` and `coming-soon`; they render without an interactive action.

Supported catalog availability states are `available`, `coming-soon`, `beta`, and `disabled`. Passport Photo Maker has `implementationStatus: implemented`, an Available card, and its existing route. Other listed tools have `implementationStatus: planned`, no route, and Coming Soon status. `GET /api/tools` enriches a separate `backendAvailability` field. The backend currently reports Passport processing as `COMING_SOON` because automatic face detection is unavailable; this does not hide or disable its existing manual workspace.

The current backend only exposes `AVAILABLE`, `COMING_SOON`, and `UNAVAILABLE`. These map to `available`, `coming-soon`, and `disabled` in `backendAvailability`. Do not modify the API solely to match the richer frontend catalog type. Backend connectivity is shown separately in the shared header and never blocks catalog rendering.

## Categories and counts

The catalog currently lists 37 entries: 7 image tools, 6 document tools, 8 student tools, 8 office tools, and 8 creator tools. These counts describe catalog cards, not completed features. All entries besides the existing Passport Photo Maker workspace are planned and non-interactive.

Initial display order: Passport Photo Maker, Form Upload Ready, Smart Document Scanner, Signature Extractor, Smart PDF Organizer, Background Remover, Assignment Formatter, Receipt to Excel, Subtitle Generator, Bulk Image Processor, Bulk Certificate Generator, and Audio Cleaner. Remaining planned entries follow in the stable catalog order.

Categories are `Documents`, `Images`, `Students`, `Office`, and `Creators`, plus the `All Tools` filter. Search checks name, description, category, and keywords; category selection and search are applied together.

Catalog entries by category:

- **Images:** Passport Photo Maker, Background Remover, Signature Extractor, Bulk Image Processor, Smart Photo Sheet, Product Photo Maker, Image Format Converter.
- **Documents:** Form Upload Ready, Smart Document Scanner, Smart PDF Organizer, ID Card Print Maker, Image to Editable Text, Sensitive Document Redactor.
- **Students:** Assignment Formatter, Practical File Generator, Notes Digitizer, Study Material Generator, Resume Builder, Attendance Calculator, Certificate Organizer, Presentation Generator.
- **Office:** Invoice Generator, Receipt to Excel, Excel Data Cleaner, Bulk Certificate Generator, Letter Generator, Bulk File Renamer, QR Code Generator, Meeting Notes Organizer.
- **Creators:** Smart Thumbnail Resizer, Subtitle Generator, Silence Remover, Audio Cleaner, Video Compressor, Social Media Content Pack, Watermark Applicator, Video to Audio.

## Availability rules

- `available`: an implemented module with a registered real route; backend outages do not alter this implementation state.
- `beta`: a real, explicitly beta module with a registered route.
- `coming-soon`: planned or incomplete; no fake workspace or processing action.
- `disabled`: a real route is currently unavailable; show no action.

The catalog owns each implemented tool's frontend route, and `toolUiRegistry.ts` maps that ID to its React component. Backend metadata remains authoritative for backend processing availability. A card must never grant a capability merely by changing its status.
