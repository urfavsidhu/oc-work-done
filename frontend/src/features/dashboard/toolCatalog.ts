import type { ToolDescriptor } from '../../api/types';

export type ToolCategory = 'Documents' | 'Images' | 'Students' | 'Office' | 'Creators';
export type CatalogAvailability = 'available' | 'coming-soon' | 'beta' | 'disabled';
export type ImplementationStatus = 'implemented' | 'planned';
export type ToolIconName = 'image' | 'document' | 'student' | 'office' | 'creator';

interface CatalogToolMetadata {
  id: string;
  name: string;
  description: string;
  category: ToolCategory;
  icon: ToolIconName;
  implementationStatus: ImplementationStatus;
  status: CatalogAvailability;
  backendAvailability: CatalogAvailability | 'unknown';
  keywords: string[];
  featured: boolean;
  sortOrder: number;
}

export type CatalogTool =
  | (CatalogToolMetadata & { implementationStatus: 'implemented'; route: string })
  | (CatalogToolMetadata & { implementationStatus: 'planned'; route?: never });

const planned = (
  id: string,
  name: string,
  description: string,
  category: ToolCategory,
  icon: ToolIconName,
  keywords: string[],
  sortOrder: number,
  featured = false,
): CatalogTool => ({
  id,
  name,
  description,
  category,
  icon,
  implementationStatus: 'planned',
  status: 'coming-soon',
  backendAvailability: 'unknown',
  keywords,
  featured,
  sortOrder,
});

const toolDefinitions: CatalogTool[] = [
  {
    id: 'passport-photo-maker',
    name: 'Passport Photo Maker',
    description: 'Prepare correctly sized passport photos and arrange them on an A4 sheet.',
    category: 'Images',
    icon: 'image',
    implementationStatus: 'implemented',
    status: 'available',
    backendAvailability: 'unknown',
    route: '/passport-photo',
    keywords: ['passport', 'photo', 'crop', 'a4', 'image'],
    featured: true,
    sortOrder: 1,
  },
  planned(
    'background-remover',
    'Background Remover',
    'Replace an image background with a clean solid color.',
    'Images',
    'image',
    ['photo', 'portrait', 'remove'],
    2,
  ),
  planned(
    'signature-extractor',
    'Signature Extractor',
    'Separate a signature from a scanned page.',
    'Images',
    'image',
    ['scan', 'ink', 'document'],
    3,
    true,
  ),
  planned(
    'bulk-image-processor',
    'Bulk Image Processor',
    'Apply common image adjustments to a group of files.',
    'Images',
    'image',
    ['batch', 'resize', 'images'],
    4,
  ),
  planned(
    'smart-photo-sheet',
    'Smart Photo Sheet',
    'Arrange repeated photos into a print-ready sheet preview.',
    'Images',
    'image',
    ['layout', 'a4', 'photos'],
    5,
  ),
  planned(
    'product-photo-maker',
    'Product Photo Maker',
    'Prepare consistent product images for your listings.',
    'Images',
    'image',
    ['store', 'catalog'],
    6,
  ),
  planned(
    'image-format-converter',
    'Image Format Converter',
    'Convert images between common file formats.',
    'Images',
    'image',
    ['jpeg', 'png', 'convert'],
    7,
  ),
  planned(
    'form-upload-ready',
    'Form Upload Ready',
    'Prepare documents for common online form requirements.',
    'Documents',
    'document',
    ['forms', 'upload', 'documents'],
    8,
    true,
  ),
  planned(
    'smart-document-scanner',
    'Smart Document Scanner',
    'Turn document photos into clean, readable scans.',
    'Documents',
    'document',
    ['scan', 'paper', 'ocr'],
    9,
    true,
  ),
  planned(
    'smart-pdf-organizer',
    'Smart PDF Organizer',
    'Organize and combine PDF documents.',
    'Documents',
    'document',
    ['pdf', 'files', 'pages'],
    10,
  ),
  planned(
    'id-card-print-maker',
    'ID Card Print Maker',
    'Arrange ID card images in a clear sheet preview.',
    'Documents',
    'document',
    ['id', 'card', 'layout'],
    11,
  ),
  planned(
    'image-to-editable-text',
    'Image to Editable Text',
    'Extract text from a document image.',
    'Documents',
    'document',
    ['ocr', 'text', 'scan'],
    12,
  ),
  planned(
    'sensitive-document-redactor',
    'Sensitive Document Redactor',
    'Mark private details for removal from a document.',
    'Documents',
    'document',
    ['privacy', 'redact', 'pdf'],
    13,
  ),
  planned(
    'assignment-formatter',
    'Assignment Formatter',
    'Format assignments with consistent document styling.',
    'Students',
    'student',
    ['school', 'format', 'writing'],
    14,
  ),
  planned(
    'practical-file-generator',
    'Practical File Generator',
    'Organize practical work into a structured document.',
    'Students',
    'student',
    ['school', 'lab', 'report'],
    15,
  ),
  planned(
    'notes-digitizer',
    'Notes Digitizer',
    'Turn handwritten notes into organized digital notes.',
    'Students',
    'student',
    ['study', 'scan', 'text'],
    16,
  ),
  planned(
    'study-material-generator',
    'Study Material Generator',
    'Organize supplied material into study notes.',
    'Students',
    'student',
    ['learning', 'notes'],
    17,
  ),
  planned(
    'resume-builder',
    'Resume Builder',
    'Arrange experience and skills into a clear resume.',
    'Students',
    'student',
    ['cv', 'career', 'job'],
    18,
  ),
  planned(
    'attendance-calculator',
    'Attendance Calculator',
    'Calculate attendance totals from entered records.',
    'Students',
    'student',
    ['school', 'percentage'],
    19,
  ),
  planned(
    'certificate-organizer',
    'Certificate Organizer',
    'Keep certificate files organized by category.',
    'Students',
    'student',
    ['records', 'files'],
    20,
  ),
  planned(
    'presentation-generator',
    'Presentation Generator',
    'Structure supplied content into presentation slides.',
    'Students',
    'student',
    ['slides', 'school'],
    21,
  ),
  planned(
    'invoice-generator',
    'Invoice Generator',
    'Create a clear invoice from entered line items.',
    'Office',
    'office',
    ['billing', 'business'],
    22,
  ),
  planned(
    'receipt-to-excel',
    'Receipt to Excel',
    'Organize receipt details into a spreadsheet.',
    'Office',
    'office',
    ['expense', 'receipt', 'spreadsheet'],
    23,
  ),
  planned(
    'excel-data-cleaner',
    'Excel Data Cleaner',
    'Find and tidy common spreadsheet data issues.',
    'Office',
    'office',
    ['csv', 'spreadsheet', 'data'],
    24,
  ),
  planned(
    'bulk-certificate-generator',
    'Bulk Certificate Generator',
    'Prepare certificates from a set of supplied details.',
    'Office',
    'office',
    ['documents', 'batch'],
    25,
  ),
  planned(
    'letter-generator',
    'Letter Generator',
    'Arrange supplied details into a formatted letter.',
    'Office',
    'office',
    ['writing', 'document'],
    26,
  ),
  planned(
    'bulk-file-renamer',
    'Bulk File Renamer',
    'Rename a group of files using a consistent pattern.',
    'Office',
    'office',
    ['files', 'batch'],
    27,
  ),
  planned(
    'qr-code-generator',
    'QR Code Generator',
    'Create a QR code from supplied text or a link.',
    'Office',
    'office',
    ['scan', 'link'],
    28,
  ),
  planned(
    'meeting-notes-organizer',
    'Meeting Notes Organizer',
    'Organize meeting notes into clear sections.',
    'Office',
    'office',
    ['minutes', 'writing'],
    29,
  ),
  planned(
    'smart-thumbnail-resizer',
    'Smart Thumbnail Resizer',
    'Resize images for common thumbnail formats.',
    'Creators',
    'creator',
    ['video', 'image', 'social'],
    30,
  ),
  planned(
    'subtitle-generator',
    'Subtitle Generator',
    'Create timed subtitles from audio or video.',
    'Creators',
    'creator',
    ['captions', 'video', 'audio'],
    31,
  ),
  planned(
    'silence-remover',
    'Silence Remover',
    'Trim silent sections from an audio recording.',
    'Creators',
    'creator',
    ['audio', 'edit'],
    32,
  ),
  planned(
    'audio-cleaner',
    'Audio Cleaner',
    'Reduce common noise in an audio recording.',
    'Creators',
    'creator',
    ['sound', 'recording'],
    33,
  ),
  planned(
    'video-compressor',
    'Video Compressor',
    'Reduce video file size with configurable output.',
    'Creators',
    'creator',
    ['media', 'file'],
    34,
  ),
  planned(
    'social-media-content-pack',
    'Social Media Content Pack',
    'Organize content assets for social channels.',
    'Creators',
    'creator',
    ['posts', 'creator'],
    35,
  ),
  planned(
    'watermark-applicator',
    'Watermark Applicator',
    'Add a visible watermark to image files.',
    'Creators',
    'creator',
    ['image', 'branding'],
    36,
  ),
  planned(
    'video-to-audio',
    'Video to Audio',
    'Extract an audio track from a video file.',
    'Creators',
    'creator',
    ['media', 'convert'],
    37,
  ),
];

const requestedInitialOrder = [
  'passport-photo-maker',
  'form-upload-ready',
  'smart-document-scanner',
  'signature-extractor',
  'smart-pdf-organizer',
  'background-remover',
  'assignment-formatter',
  'receipt-to-excel',
  'subtitle-generator',
  'bulk-image-processor',
  'bulk-certificate-generator',
  'audio-cleaner',
];
const priorityIds = new Set(requestedInitialOrder);
const initialTools = requestedInitialOrder.flatMap((id) => {
  const tool = toolDefinitions.find((candidate) => candidate.id === id);
  return tool ? [tool] : [];
});
const remainingTools = toolDefinitions
  .filter((tool) => !priorityIds.has(tool.id))
  .sort((first, second) => first.sortOrder - second.sortOrder);

export const toolCatalog = [...initialTools, ...remainingTools].map((tool, index) => ({
  ...tool,
  sortOrder: index + 1,
}));

export const categories = [
  'All Tools',
  'Documents',
  'Images',
  'Students',
  'Office',
  'Creators',
] as const;
export type ToolCategoryFilter = (typeof categories)[number];

export const featuredToolIds = [
  'passport-photo-maker',
  'form-upload-ready',
  'smart-document-scanner',
  'signature-extractor',
] as const;

export function filterTools(
  tools: readonly CatalogTool[],
  search: string,
  category: ToolCategoryFilter,
): CatalogTool[] {
  const query = search.trim().toLocaleLowerCase();
  return tools
    .filter((tool) => {
      const inCategory = category === 'All Tools' || tool.category === category;
      const searchable = [tool.name, tool.description, tool.category, ...tool.keywords]
        .join(' ')
        .toLocaleLowerCase();
      return inCategory && (!query || searchable.includes(query));
    })
    .sort((first, second) => first.sortOrder - second.sortOrder);
}
export function mergeBackendTools(
  catalog: readonly CatalogTool[],
  backendTools: readonly ToolDescriptor[],
): CatalogTool[] {
  const authoritative = new Map(backendTools.map((tool) => [tool.id, tool]));
  return catalog.map((tool) => {
    const backendTool = authoritative.get(tool.id);
    if (!backendTool) return tool;
    const backendAvailability: CatalogAvailability =
      backendTool.availability === 'AVAILABLE'
        ? 'available'
        : backendTool.availability === 'UNAVAILABLE'
          ? 'disabled'
          : 'coming-soon';
    const category = backendTool.category.toLowerCase() === 'photo' ? 'Images' : tool.category;
    return {
      ...tool,
      name: backendTool.displayName,
      description: backendTool.description,
      category,
      backendAvailability,
    };
  });
}
