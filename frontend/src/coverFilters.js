// Visual filters an admin can apply to a story cover. The id is stored with the story (backend list: Story.FILTERS).
export const COVER_FILTERS = [
  { id: 'none', label: 'Original', css: '' },
  { id: 'grayscale', label: 'Black & white', css: 'grayscale(1) contrast(1.05)' },
  { id: 'sepia', label: 'Sepia', css: 'sepia(.85) contrast(1.05)' },
  { id: 'warm', label: 'Warm', css: 'sepia(.35) saturate(1.3) hue-rotate(-10deg) brightness(1.04)' },
  { id: 'cool', label: 'Cool', css: 'saturate(1.1) hue-rotate(15deg) brightness(1.02) contrast(1.03)' },
  { id: 'vivid', label: 'Vivid', css: 'saturate(1.6) contrast(1.1)' },
  { id: 'faded', label: 'Faded', css: 'saturate(.6) contrast(.85) brightness(1.1)' },
  { id: 'dramatic', label: 'Dramatic', css: 'contrast(1.35) saturate(1.15) brightness(.92)' },
  { id: 'dream', label: 'Dreamy', css: 'blur(1.2px) brightness(1.1) saturate(1.2)' },
  { id: 'night', label: 'Night', css: 'brightness(.6) contrast(1.15) saturate(.85) hue-rotate(190deg)' },
  { id: 'vintage', label: 'Vintage', css: 'sepia(.5) contrast(.92) saturate(.85) brightness(1.05)' },
  { id: 'golden', label: 'Golden', css: 'sepia(.6) saturate(1.7) hue-rotate(-12deg)' },
  { id: 'noir', label: 'Noir', css: 'grayscale(1) contrast(1.5) brightness(.85)' },
  { id: 'soft', label: 'Soft', css: 'contrast(.92) brightness(1.08) saturate(.9)' },
  { id: 'invert', label: 'Negative', css: 'invert(1)' },
];

/** CSS filter string for a stored filter id ('' when none or unknown). */
export const coverCss = (id) => COVER_FILTERS.find((f) => f.id === id)?.css || '';
