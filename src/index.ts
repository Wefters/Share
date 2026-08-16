import { definePlugin } from "@wefterjs/core";

export interface ShareOptions {
  title?: string;
  text?: string;
  url?: string;
  dialogTitle?: string;
}

export interface ShareResult {
  completed: boolean;
}

export interface CanShareResult {
  value: boolean;
}

export const Share = definePlugin<{
  share: (options: ShareOptions) => Promise<ShareResult>;
  canShare: () => Promise<CanShareResult>;
}>("share", {
  share: true,
  canShare: true,
});
