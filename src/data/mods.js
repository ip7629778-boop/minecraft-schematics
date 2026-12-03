/**
 * Mod Catalog, Multi-Loader Compatibility Matrix, and Release Ledger for ip762 Mods.
 *
 * When Flagship Mod 01 ships, append its metadata to `MODS` and its compiled
 * artifacts to `RELEASES` — the showcase spreads and download ledger update automatically.
 *
 * Example MOD entry:
 * {
 *   id: 'flagship-mod-01',
 *   name: 'Mod Name',
 *   tagline: 'One-sentence description of what the mod adds to Minecraft.',
 *   summary: 'Concise breakdown of gameplay mechanics, progression, and server behavior.',
 *   status: 'Released',
 *   loaders: ['Fabric', 'NeoForge'],
 *   minecraftVersions: '1.21.1 – 1.21.5',
 *   environment: 'Client + Server',
 *   downloadUrl: 'https://github.com/ip7629778-boop/minecraft-schematics/releases/latest',
 *   repoUrl: 'https://github.com/ip7629778-boop/minecraft-schematics',
 * }
 *
 * Example RELEASE entry:
 * {
 *   id: 'mod-1.0.0-fabric-1.21.4',
 *   modName: 'Mod Name',
 *   version: '1.0.0',
 *   loader: 'Fabric',
 *   minecraft: '1.21.4',
 *   date: '2026-12-15',
 *   sha256: 'a1b2c3d4',
 *   downloadUrl: 'https://github.com/ip7629778-boop/minecraft-schematics/releases/latest',
 * }
 */

export const STUDIO_REPO_URL = 'https://github.com/ip7629778-boop/minecraft-schematics';
export const STUDIO_RELEASES_URL = `${STUDIO_REPO_URL}/releases`;
export const STUDIO_ISSUES_URL = `${STUDIO_REPO_URL}/issues`;
export const STUDIO_SUPPORT_URL = 'https://www.paypal.biz/ishanpoudel887';

export const LOADER_FILTERS = ['All', 'Fabric', 'NeoForge', 'Forge'];
export const MC_VERSION_FILTERS = ['All', '1.21.5', '1.21.4', '1.21.1', '1.20.1'];

export const COMPAT_MATRIX = {
  '1.21.5': {
    java: 'Java 21',
    environment: 'Client + Dedicated Server',
    loaders: [
      { name: 'Fabric', requirement: 'Fabric Loader 0.16+ · Fabric API', status: 'Target' },
      { name: 'NeoForge', requirement: 'NeoForge 21.5+', status: 'Target' },
      { name: 'Forge', requirement: 'Legacy branch (1.20.1)', status: 'Legacy' },
    ],
  },
  '1.21.4': {
    java: 'Java 21',
    environment: 'Client + Dedicated Server',
    loaders: [
      { name: 'Fabric', requirement: 'Fabric Loader 0.16+ · Fabric API', status: 'Live' },
      { name: 'NeoForge', requirement: 'NeoForge 21.4+', status: 'Live' },
      { name: 'Forge', requirement: 'Forge 54+', status: 'Optional' },
    ],
  },
  '1.21.1': {
    java: 'Java 21',
    environment: 'Client + Dedicated Server',
    loaders: [
      { name: 'Fabric', requirement: 'Fabric Loader 0.16+ · Fabric API', status: 'Live' },
      { name: 'NeoForge', requirement: 'NeoForge 21.1 LTS', status: 'Live' },
      { name: 'Forge', requirement: 'Forge 52+', status: 'Optional' },
    ],
  },
  '1.20.1': {
    java: 'Java 17',
    environment: 'Client + Dedicated Server',
    loaders: [
      { name: 'Fabric', requirement: 'Fabric Loader 0.15+ · Fabric API', status: 'Live' },
      { name: 'Forge', requirement: 'Forge 47.2+ LTS', status: 'Live' },
      { name: 'NeoForge', requirement: 'Forge-compatible on 1.20.1', status: 'Compat' },
    ],
  },
};

export const MODS = [
  {
    id: 'pale-shadow',
    name: 'Pale Shadow',
    tagline:
      'A persistent supernatural rival who stalks your world, raids your chests with real clues, adapts to your combat style, and commands a dark village.',
    summary:
      'Introduces four dark faction entities (Pale Rival, Shadow Scout, Night Pilferer, Enclave Warden), silent close-range stalking, 4-tier escalation (Wooden Sword without shield → Iron → Diamond → Netherite) with special boss drops, coordinated 2-entity distraction heists and remote raids with troll notes, double-size Hollow Enclave villages defended by 5 Pale Shadows and a guarded two-level Vault Sanctum, plus craftable counterplay tools.',
    status: 'v1.0.0 Live',
    loaders: ['Fabric', 'NeoForge', 'Forge'],
    minecraftVersions: '1.21.4 · 1.21.1 · 1.20.1',
    environment: 'Client + Server',
    downloadUrl: './downloads/pale-shadow-1.0.0+1.21.4-fabric.jar',
    repoUrl: `${STUDIO_REPO_URL}/tree/main/mods/pale-shadow`,
  },
];

export const RELEASES = [
  {
    id: 'pale-shadow-1.0.0-fabric-1.21.4',
    modName: 'Pale Shadow',
    version: '1.0.0',
    loader: 'Fabric',
    minecraft: '1.21.4',
    date: '2026-12-03',
    sha256: '086890AD0354',
    downloadUrl: './downloads/pale-shadow-1.0.0+1.21.4-fabric.jar',
  },
  {
    id: 'pale-shadow-1.0.0-neoforge-1.21.4',
    modName: 'Pale Shadow',
    version: '1.0.0',
    loader: 'NeoForge',
    minecraft: '1.21.4',
    date: '2026-12-03',
    sha256: 'E61BA750297E',
    downloadUrl: './downloads/pale-shadow-1.0.0+1.21.4-neoforge.jar',
  },
  {
    id: 'pale-shadow-1.0.0-fabric-1.21.1',
    modName: 'Pale Shadow',
    version: '1.0.0',
    loader: 'Fabric',
    minecraft: '1.21.1',
    date: '2026-12-03',
    sha256: '379470E544E2',
    downloadUrl: './downloads/pale-shadow-1.0.0+1.21.1-fabric.jar',
  },
  {
    id: 'pale-shadow-1.0.0-neoforge-1.21.1',
    modName: 'Pale Shadow',
    version: '1.0.0',
    loader: 'NeoForge',
    minecraft: '1.21.1',
    date: '2026-12-03',
    sha256: 'BC18E7C70DC2',
    downloadUrl: './downloads/pale-shadow-1.0.0+1.21.1-neoforge.jar',
  },
  {
    id: 'pale-shadow-1.0.0-fabric-1.20.1',
    modName: 'Pale Shadow',
    version: '1.0.0',
    loader: 'Fabric',
    minecraft: '1.20.1',
    date: '2026-12-03',
    sha256: '9F87F2F0D2EE',
    downloadUrl: './downloads/pale-shadow-1.0.0+1.20.1-fabric.jar',
  },
  {
    id: 'pale-shadow-1.0.0-forge-1.20.1',
    modName: 'Pale Shadow',
    version: '1.0.0',
    loader: 'Forge',
    minecraft: '1.20.1',
    date: '2026-12-03',
    sha256: '5638BBDB1D90',
    downloadUrl: './downloads/pale-shadow-1.0.0+1.20.1-forge.jar',
  },
];

export const ENGINEERING_STANDARDS = [
  {
    label: 'Originality',
    title: 'New gameplay systems, never recycled utilities',
    detail:
      'The earlier catalog was cleared so every upcoming release introduces distinct mechanics, progression, and world interaction built from scratch.',
  },
  {
    label: 'Multi-loader',
    title: 'Shared core for Fabric, NeoForge, and Forge',
    detail:
      'Core logic is kept loader-agnostic so worlds, saves, and server configs behave consistently across Fabric, NeoForge, and Forge builds.',
  },
  {
    label: 'Verification',
    title: 'Client + dedicated server parity before publish',
    detail:
      'Every JAR is smoke-tested on both integrated client and headless dedicated server, then published directly on GitHub with SHA-256 hashes.',
  },
];

export const LOADER_GUIDES = {
  Fabric: {
    dependency: 'Requires Fabric Loader and matching Fabric API JAR for your Minecraft version.',
    steps: [
      'Install Fabric Loader for your target Minecraft version (1.20.1 or 1.21.x).',
      'Download Fabric API matching the exact same Minecraft version and place it in your mods folder.',
      'Drop the ip762 mod Fabric JAR into your mods folder and launch Minecraft.',
    ],
  },
  NeoForge: {
    dependency: 'Requires NeoForge 21.1+ (Java 21). No external library mod required.',
    steps: [
      'Install the NeoForge profile matching your target Minecraft 1.21.x release.',
      'Download the NeoForge build of the mod from the Release Ledger above.',
      'Place the JAR inside your mods folder and launch your NeoForge profile.',
    ],
  },
  Forge: {
    dependency: 'Requires Forge 47.2+ for Minecraft 1.20.1 (Java 17). No external library mod required.',
    steps: [
      'Install Minecraft Forge 47.2 or newer for Minecraft 1.20.1.',
      'Download the Forge build of the mod from the Release Ledger above.',
      'Place the JAR inside your mods folder and launch your Forge profile.',
    ],
  },
};

export const MODS_FOLDER_PATHS = {
  Windows: '%APPDATA%\\.minecraft\\mods',
  macOS: '~/Library/Application Support/minecraft/mods',
  Linux: '~/.minecraft/mods',
};
