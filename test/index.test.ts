// @vitest-environment jsdom
import { afterEach, describe, expect, it } from "vitest";
import { installMockBridge, uninstallMockBridge } from "@wefterjs/core/testing";
import { WefterBridgeError } from "@wefterjs/core";
import { Share } from "../src/index.js";

afterEach(() => {
  uninstallMockBridge();
});

describe("Share.share", () => {
  it("passes every option to native code and resolves when the share completes", async () => {
    const options = { title: "Title", text: "Text", url: "https://example.com", dialogTitle: "Share via" };
    installMockBridge({
      share: (method, payload) => {
        expect(method).toBe("share");
        expect(payload).toEqual(options);
        return { completed: true };
      },
    });

    await expect(Share.share(options)).resolves.toEqual({ completed: true });
  });

  it("resolves with completed: false when the user dismisses the sheet", async () => {
    installMockBridge({ share: () => ({ completed: false }) });

    await expect(Share.share({ text: "Text" })).resolves.toEqual({ completed: false });
  });

  it("rejects with the native error when there is nothing to share", async () => {
    installMockBridge({
      share: () => {
        throw new WefterBridgeError("INVALID_ARGUMENT", "At least one of 'text' or 'url' must be provided.");
      },
    });

    await expect(Share.share({})).rejects.toThrow("At least one of 'text' or 'url' must be provided.");
  });
});

describe("Share.canShare", () => {
  it("resolves with whether the device can share", async () => {
    installMockBridge({
      share: (method) => {
        expect(method).toBe("canShare");
        return { value: true };
      },
    });

    await expect(Share.canShare()).resolves.toEqual({ value: true });
  });
});
