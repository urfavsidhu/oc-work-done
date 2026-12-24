import { useRef, type PointerEvent as ReactPointerEvent } from 'react';
import type { FaceDetection, ManualCrop } from '../../api/types';
import { sourceDeltaFromPointer } from './workflow';

interface CropEditorProps {
  imageUrl: string;
  sourceWidth: number;
  sourceHeight: number;
  crop: ManualCrop;
  aspectRatio: number;
  detections: FaceDetection[];
  selectedFaceIndex: number | null;
  onCropChange: (crop: ManualCrop) => void;
}

type DragSession = {
  mode: 'move' | 'resize';
  startX: number;
  startY: number;
  initial: ManualCrop;
};

export function CropEditor({
  imageUrl,
  sourceWidth,
  sourceHeight,
  crop,
  aspectRatio,
  detections,
  selectedFaceIndex,
  onCropChange,
}: CropEditorProps) {
  const editorRef = useRef<HTMLDivElement>(null);
  const dragRef = useRef<DragSession | null>(null);

  function beginDrag(event: ReactPointerEvent, mode: DragSession['mode']) {
    event.preventDefault();
    event.stopPropagation();
    event.currentTarget.setPointerCapture(event.pointerId);
    dragRef.current = {
      mode,
      startX: event.clientX,
      startY: event.clientY,
      initial: crop,
    };
  }

  function moveCrop(event: ReactPointerEvent) {
    const session = dragRef.current;
    const bounds = editorRef.current?.getBoundingClientRect();
    if (!session || !bounds) return;
    const delta = sourceDeltaFromPointer(
      event.clientX - session.startX,
      event.clientY - session.startY,
      bounds.width,
      bounds.height,
      sourceWidth,
      sourceHeight,
    );
    const { x: dx, y: dy } = delta;
    if (session.mode === 'move') {
      onCropChange({
        ...session.initial,
        x: Math.round(Math.min(sourceWidth - crop.width, Math.max(0, session.initial.x + dx))),
        y: Math.round(Math.min(sourceHeight - crop.height, Math.max(0, session.initial.y + dy))),
      });
      return;
    }
    const maxWidth = Math.min(
      sourceWidth - session.initial.x,
      (sourceHeight - session.initial.y) * aspectRatio,
    );
    const minWidth = Math.min(maxWidth, Math.max(413, sourceWidth * 0.12));
    const nextWidth = Math.round(
      Math.max(minWidth, Math.min(maxWidth, session.initial.width + dx)),
    );
    onCropChange({
      ...session.initial,
      width: nextWidth,
      height: Math.round(nextWidth / aspectRatio),
    });
  }

  function adjustCrop(key: string) {
    const step = key.startsWith('shift+') ? 10 : 1;
    const movement = key.replace('shift+', '');
    if (movement === 'arrowup') onCropChange({ ...crop, y: Math.max(0, crop.y - step) });
    if (movement === 'arrowdown')
      onCropChange({ ...crop, y: Math.min(sourceHeight - crop.height, crop.y + step) });
    if (movement === 'arrowleft') onCropChange({ ...crop, x: Math.max(0, crop.x - step) });
    if (movement === 'arrowright')
      onCropChange({ ...crop, x: Math.min(sourceWidth - crop.width, crop.x + step) });
    if (movement === '+' || movement === '=') {
      const maxWidth = Math.min(sourceWidth - crop.x, (sourceHeight - crop.y) * aspectRatio);
      const width = Math.min(maxWidth, crop.width + Math.max(2, Math.round(sourceWidth * 0.01)));
      onCropChange({ ...crop, width, height: Math.round(width / aspectRatio) });
    }
    if (movement === '-' || movement === '_') {
      const width = Math.max(413, crop.width - Math.max(2, Math.round(sourceWidth * 0.01)));
      onCropChange({ ...crop, width, height: Math.round(width / aspectRatio) });
    }
  }

  return (
    <div className="space-y-3">
      <div
        ref={editorRef}
        className="relative mx-auto max-w-full overflow-hidden rounded-xl bg-neutral-100"
        style={{ aspectRatio: `${sourceWidth} / ${sourceHeight}`, width: 'min(100%, 650px)' }}
      >
        <img
          alt="Uploaded source image with crop guide"
          className="absolute inset-0 size-full select-none object-fill"
          draggable={false}
          src={imageUrl}
        />
        {detections.map((face, index) => (
          <div
            key={`${face.bounds.x}-${face.bounds.y}-${index}`}
            aria-hidden="true"
            className={`face-box ${selectedFaceIndex === index ? 'border-solid border-amber-300' : ''}`}
            style={{
              left: `${(face.bounds.x / sourceWidth) * 100}%`,
              top: `${(face.bounds.y / sourceHeight) * 100}%`,
              width: `${(face.bounds.width / sourceWidth) * 100}%`,
              height: `${(face.bounds.height / sourceHeight) * 100}%`,
            }}
          />
        ))}
        <div
          aria-label="Crop frame. Use arrow keys to move one pixel, Shift plus arrow to move ten pixels, plus to enlarge, minus to reduce."
          className="crop-box"
          onKeyDown={(event) => {
            const key = `${event.shiftKey ? 'shift+' : ''}${event.key.toLowerCase()}`;
            if (
              [
                'arrowup',
                'arrowdown',
                'arrowleft',
                'arrowright',
                'shift+arrowup',
                'shift+arrowdown',
                'shift+arrowleft',
                'shift+arrowright',
                '+',
                '=',
                '-',
                '_',
              ].includes(key)
            ) {
              event.preventDefault();
              adjustCrop(key);
            }
          }}
          onPointerDown={(event) => beginDrag(event, 'move')}
          onPointerMove={moveCrop}
          onPointerUp={() => {
            dragRef.current = null;
          }}
          role="group"
          style={{
            left: `${(crop.x / sourceWidth) * 100}%`,
            top: `${(crop.y / sourceHeight) * 100}%`,
            width: `${(crop.width / sourceWidth) * 100}%`,
            height: `${(crop.height / sourceHeight) * 100}%`,
          }}
          tabIndex={0}
        >
          <span className="pointer-events-none absolute left-2 top-2 rounded bg-neutral-950/75 px-1.5 py-1 text-[10px] font-semibold text-white">
            35 Ã— 45 mm
          </span>
          <button
            aria-label="Resize crop frame. Arrow keys enlarge or reduce while keeping the photo ratio."
            className="crop-handle"
            onKeyDown={(event) => {
              if (event.key.startsWith('Arrow')) {
                event.preventDefault();
                const direction = event.key === 'ArrowLeft' || event.key === 'ArrowUp' ? -1 : 1;
                const maxWidth = Math.min(
                  sourceWidth - crop.x,
                  (sourceHeight - crop.y) * aspectRatio,
                );
                const width = Math.min(maxWidth, Math.max(413, crop.width + direction * 10));
                onCropChange({ ...crop, width, height: Math.round(width / aspectRatio) });
              }
            }}
            onPointerDown={(event) => beginDrag(event, 'resize')}
            onPointerMove={moveCrop}
            onPointerUp={() => {
              dragRef.current = null;
            }}
            type="button"
          />
        </div>
      </div>
      <p className="text-center text-xs leading-5 text-neutral-600">
        Drag the frame to move it. Use the lower-right handle to resize. Keyboard: arrows move,
        Shift + arrows move farther, + / âˆ’ resize.
      </p>
    </div>
  );
}
