/**
 * Pila LIFO global de overlays abiertos (Select, CommandPalette, Modal, SlideOver, drawer móvil).
 * Garantiza que la tecla Escape cierre únicamente el overlay más superior y permite que
 * atajos globales (como `N`) se ignoren mientras haya un diálogo activo.
 */

type EscapeHandler = () => void;

const stack: EscapeHandler[] = [];
let listenerAttached = false;

function handleDocumentKeyDown(e: KeyboardEvent) {
  if (e.key !== 'Escape' || stack.length === 0) return;
  const top = stack[stack.length - 1];
  e.preventDefault();
  e.stopImmediatePropagation();
  top();
}

function ensureListener() {
  if (listenerAttached || typeof document === 'undefined') return;
  document.addEventListener('keydown', handleDocumentKeyDown, true);
  listenerAttached = true;
}

export function registerEscapeHandler(handler: EscapeHandler): () => void {
  ensureListener();
  stack.push(handler);
  return () => {
    const idx = stack.lastIndexOf(handler);
    if (idx !== -1) stack.splice(idx, 1);
  };
}

export function hasOpenOverlay(): boolean {
  return stack.length > 0;
}
