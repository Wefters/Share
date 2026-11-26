/** Opens the system share sheet. */

import { definePlugin } from "@wefterjs/core";

/**
 * What to share. At least one of `title`, `text` or `url` is needed. `dialogTitle` titles the Android
 * chooser.
 */
export interface ShareOptions {
  title?: string;
  text?: string;
  url?: string;
  dialogTitle?: string;
}

/** Whether the user completed the share (rather than dismissing the sheet). */
export interface ShareResult {
  completed: boolean;
}

/** Whether sharing is available on this device. */
export interface CanShareResult {
  value: boolean;
}

/** The Share plugin. */
export const Share = definePlugin<{
  /** Opens the share sheet and resolves when it closes. */
  share: (options: ShareOptions) => Promise<ShareResult>;
  /** Whether the device can share. */
  canShare: () => Promise<CanShareResult>;
}>("share", {
  share: true,
  canShare: true,
});
