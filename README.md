# @wefterjs/share

Official Wefter plugin for displaying native system share sheets on Android and iOS.

## Features

- Present the native operating system share dialog.
- Share plain text, URLs, and titles to other installed applications (messaging, social media, email, notes).
- Check share capability availability before triggering the UI.
- Custom chooser dialog title support on Android.
- No runtime permissions required.

## Installation and setup

Install the plugin package in your Wefter application:

```bash
wefter add @wefterjs/share
wefter sync
```

## JavaScript API reference

Import `Share` from `@wefterjs/share`:

```ts
import { Share } from "@wefterjs/share";
```

### Check share capability

Verify if the current device and platform support sharing:

```ts
const { value: isSupported } = await Share.canShare();
console.log("Can share:", isSupported);
```

### Open share sheet

Presents the native share sheet dialog to the user:

```ts
const result = await Share.share({
  title: "Check out Wefter",
  text: "Build native mobile apps using standard web technologies.",
  url: "https://wefter.dev",
  dialogTitle: "Share with friends", // Optional header for the Android intent chooser
});

if (result.completed) {
  console.log("Share sheet was completed or dismissed");
}
```

Resolves with `{ completed: boolean }`.

## Complete usage example

```ts
import { Share } from "@wefterjs/share";

export async function shareArticle(article: {
  title: string;
  summary: string;
  url: string;
}): Promise<void> {
  const { value: canShare } = await Share.canShare();
  if (!canShare) {
    alert("Sharing is not available on this device.");
    return;
  }

  try {
    await Share.share({
      title: article.title,
      text: article.summary,
      url: article.url,
      dialogTitle: "Share article via",
    });
  } catch (error) {
    console.error("Failed to present share sheet:", error);
  }
}
```

## Platform implementation notes

### Android

- Constructs an `Intent` with action `Intent.ACTION_SEND` and MIME type `text/plain`.
- Populates `Intent.EXTRA_TEXT`, `Intent.EXTRA_SUBJECT`, and `Intent.EXTRA_TITLE`.
- Wraps the intent in `Intent.createChooser` to prompt the user with all compatible installed target apps.

### iOS

- Initializes a `UIActivityViewController` populated with the provided text and URL.
- Presents the controller modally on the active root view controller.
- Supports iPad popover presentation anchors automatically.

## License

[MIT](LICENSE) © 2026 Sandip Ghimire
