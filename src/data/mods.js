/**
 * Plug-and-play Flagship Mod Registry for ip762 Studio.
 *
 * Adding a new mod later requires only appending an object to `MODS`
 * (and its release rows to `RELEASES`). Editorial spreads and the
 * multi-loader release ledger render directly from this manifest.
 *
 * Example MOD entry:
 * {
 *   id: 'chronicle-loom',
 *   name: 'Chronicle Loom',
 *   tagline: 'Spatial timeline replay and structural Undo for survival worlds.',
 *   summary: 'Records block-level deltas inside bounded chunks so builders can scrub, fork, and replay architectural experiments without world backups.',
 *   status: 'Released',
 *   loaders: ['Fabric', 'NeoForge'],
 *   minecraftVersions: '1.21.1 – 1.21.5',
 *   license: 'MIT',
 *   repoUrl: 'https://github.com/ip7629778-boop/minecraft-schematics',
 * }
 *
 * Example RELEASE entry:
 * {
 *   id: 'chronicle-loom-1.0.0-fabric-1.21.4',
 *   modName: 'Chronicle Loom',
 *   version: '1.0.0',
 *   loader: 'Fabric',
 *   minecraft: '1.21.4',
 *   date: '2026-12-15',
 *   sha256: 'a1b2c3d4',
 *   downloadUrl: 'https://github.com/ip7629778-boop/minecraft-schematics/releases/latest',
 * }
 */

export const STUDIO_REPO_URL = 'https://github.com/ip7629778-boop/minecraft-schematics';

export const LOADER_TARGETS = ['All', 'Fabric', 'NeoForge', 'Forge'];

export const MODS = [];

export const RELEASES = [];

export const STUDIO_BENCH = [
  {
    label: 'Architecture',
    title: 'Multi-loader core from day one',
    detail:
      'Shared gameplay systems live in a loader-neutral core with thin adapters for Fabric, NeoForge, and Forge across Minecraft 1.20.1 through 1.21.5.',
  },
  {
    label: 'Design rule',
    title: 'Original mechanics, never reskinned clones',
    detail:
      'Every flagship project starts with a distinct interaction model tested as a standalone prototype before a single Minecraft class is written.',
  },
  {
    label: 'Distribution',
    title: 'Direct signed builds and public source',
    detail:
      'Every release ships with MIT-licensed source code, SHA-256 checksums, and direct GitHub release links without redirect pages or trackers.',
  },
];
