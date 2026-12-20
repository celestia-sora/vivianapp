# Native Companion alpha
The shared rounded scene keeps the camera, scene and selected avatar in the native Companion frame. The Android composer, native attachment routes, and app dock are separate; the + sheet has file, camera, and photo choices. Choosing a file prepares an image or a short UTF-8 draft. It does not claim PDF/DOCX transfer.

Character can import VRM or FBX locally with Android's picker. The normal ZIP/cloud workflow also accepts a selected VRM/FBX entry. Standalone models with external texture dependencies need a package that includes those files. A model frame supports drag, pinch, double-tap reset, and a hold menu. Live2D and 3D never share a canvas. Imported local models are not sent to the cloud by the import button.

The installed 3D runtime is a local transparent canvas only. It does not load Vivian's website or remote model resources. scripts/avatar3d/build-renderer.mjs rebuilds it from the named web revision and existing pinned dependencies. Dependency licenses are in app/src/main/assets/avatar3d/NOTICE.txt.

Build the account-capable Android app in the normal release pipeline without preview flags. The separate -PvivianPreview=true debug app has no production authentication callback or Internet permission; it uses original synthetic geometry to avoid displaying imported avatars or personal images. That fixture is not part of the normal release assets.
