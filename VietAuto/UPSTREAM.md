# VietAuto VF6 provenance

Base: https://github.com/prototux/AARE

Imported revision: `56ffb5228e74669c5a6aa51c421969c898c54571` (main), 2026-12-15.

The original GPL-3.0 license is preserved in LICENSE. Original third-party license notices and source files remain in this tree. Original project documentation remains in README.md and docs/.

Local work adds the `workspace` package, a 1–4 app workspace with 12 layouts, a vehicle clock/speed card, configuration and tests. It integrates that workspace into the phone home page and car runtime. Application label, installation ID, provider authority, initial screen, theme default, version and upstream update-check behavior are changed for this fork. Vietnamese resources cover the primary setup flow.

Version 0.2.0 adds persistent drag-resizable split groups and an installed-app picker on each car pane and on the phone preview. The `updates` package reads only vietho88/Vietauto Releases, downloads bounded APKs, checks hashes/package/version/signing identity and opens Android's installer via a private FileProvider. The `debugcontrol` package adds opt-in debugging policies, a one-time fixed Shizuku grant to this app only, disconnect countdown/alarm cancellation, developer-setting control and a boot-time USB ADB setting. It does not automatically restart Shizuku. These device-specific policies are separate from exported settings.

This is an experimental fork for testing with a VinFast VF6. It is not affiliated with VinFast, Google, AARE or TPlay. TPlay's public website informed the feature grouping and visual direction; no TPlay Android code or graphical assets are incorporated.

The POSIX shell-quoting test feeds its script through stdin so it can run under native Windows Java with Git's MSYS shell; its original quoting cases and assertions are retained. The Windows build script supplies Git's POSIX tools and disables MSYS argument globbing for that build process.

The upstream Xposed module is retained as source, but has not been adapted for this fork's package ID. The intended setup uses Shizuku and phone-app surfaces, not the optional Xposed host shims.

Version 0.3.0 completes Vietnamese default and vi resource catalogs, fixes the app locale to Vietnamese, removes the About route and page, and changes user-facing branding to VietAuto. The updater reads a public static manifest on the owner repository, with a Release attachment fallback, instead of calling the GitHub REST API. Package/interop identifiers and legal provenance remain intact for compatibility.

The owner-requested v0.3 passenger profile enables the existing passenger mode once on install/upgrade and preserves later opt-out. The phone home page visibly indicates the mode and warns the driver not to interact or watch video while driving. Vehicle telemetry remains real; no Android/third-party access, DRM or device restrictions are bypassed.

Version 0.5.0 adds an original configurable workspace dock and Vietnamese phone editor (dock package), four edge positions, three background treatments, independently scrollable ordered groups, a movable divider, app/layout shortcuts, auto-hide with edge recovery and a persisted floating button. The workspace keeps a single content composition location across dock modes; its legacy shell rail is replaced by the dock. Existing app-switch/preset transactions still validate privileges, preserve pane identities and commit only after launch success. Dock configuration is included in settings backup without granting privileges.
