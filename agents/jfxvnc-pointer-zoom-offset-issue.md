# Mouse pointer is offset when the VNC view is scaled (zoom != 1.0)

> Issue draft for comtel2000/jfxvnc. Copy the content below into a new issue.

---

## Describe the bug

When the remote framebuffer is displayed at a zoom level other than `1.0` (for example when the view is fitted to the window, e.g. `0.9x`), mouse clicks and pointer movement are sent to the wrong remote coordinates. The remote cursor appears up and to the left of the real mouse position, and the error grows with both the zoom ratio and the cursor position.

As soon as the window is resized (which makes the zoom property change), the pointer becomes correctly aligned and stays correct afterwards — even after restoring the window size. This strongly suggests a one-time initialization problem when the zoom handler is registered.

## Steps to reproduce

1. Connect to a VNC server whose framebuffer does not match the view size, so the view is scaled (`zoomLevel < 1.0`).
2. Move the mouse over the remote desktop and compare the real pointer position with the remote cursor.
3. Observe that the remote cursor trails the real pointer (offset roughly 15–20 px at the top-left, larger towards the bottom-right).
4. Slightly resize the window (or maximize and restore it).
5. Observe that the pointer is now correctly aligned.

## Expected behavior

The remote cursor should track the real mouse position from the very first mouse event, regardless of the initial zoom level.

## Root cause

`org.jfxvnc.ui.PointerEventHandler.registerZoomLevel(DoubleProperty)` only attaches a change listener:

```java
public void registerZoomLevel(DoubleProperty zoom) {
    zoom.addListener(l -> zoomLevel = zoom.get());
}
```

The `zoomLevel` field is initialized to `1.0`, and the listener only fires when the property **changes**. It never reads the property's current value at registration time.

During connection, `org.jfxvnc.net.rfb.codec.ProtocolHandler` sends the `ConnectInfoEvent` (which causes the application to compute and set the fit-to-window zoom, e.g. `0.9`) **before** it calls `render.registerInputEventListener(...)`, which is where `registerZoomLevel(...)` is invoked. As a result, the handler is registered when the zoom is already `0.9`, but its internal `zoomLevel` stays at `1.0`. All subsequent mouse events are converted with `event.getX() / zoomLevel` using the stale `1.0`, producing the offset.

Resizing the window changes the zoom property, which fires the listener and finally synchronizes `zoomLevel` — exactly matching the "it aligns after I resize" behavior.

## Suggested fix

Read the current value when registering, in addition to attaching the listener:

```java
public void registerZoomLevel(DoubleProperty zoom) {
    zoomLevel = zoom.get();                       // add this line
    zoom.addListener(l -> zoomLevel = zoom.get());
}
```

This is a one-line, backward-compatible change: it only affects the initial state and does not alter any behavior after the zoom property starts changing.

## Environment

- jfxvnc version: `2.0.0-rc2` (`jfxvnc-net` and `jfxvnc-ui`)
- Java / JavaFX: Java 21, JavaFX 21
- VNC server: Docker VNC container (e.g. TigerVNC), framebuffer larger than the initial view area
- OS: macOS

## Additional context

We worked around this locally by shadowing the class with a patched copy of `org.jfxvnc.ui.PointerEventHandler` on the classpath, but fixing it upstream would be preferable.
