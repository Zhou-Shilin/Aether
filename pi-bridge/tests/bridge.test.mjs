import assert from "node:assert/strict";
import { spawn } from "node:child_process";
import { copyFile, mkdtemp, mkdir, readFile, rm, writeFile } from "node:fs/promises";
import { createServer } from "node:http";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { createInterface } from "node:readline";
import { afterEach, test } from "node:test";
import {
  createBashToolDefinition,
  createEditToolDefinition,
  createFindToolDefinition,
  createGrepToolDefinition,
  createLsToolDefinition,
  createReadToolDefinition,
  createWriteToolDefinition,
} from "@earendil-works/pi-coding-agent";

const activeClients = new Set();

class BridgeClient {
  constructor(environment = {}, bridgePath = "dist/bridge.mjs", cwd = process.cwd()) {
    this.child = spawn(process.execPath, [bridgePath], {
      cwd,
      stdio: ["pipe", "pipe", "pipe"],
      env: { ...process.env, ...environment },
    });
    this.pending = new Map();
    this.events = [];
    this.eventWaiters = [];
    this.stderr = "";
    createInterface({ input: this.child.stdout }).on("line", (line) => {
      if (!line.trim()) return;
      let frame;
      try {
        frame = JSON.parse(line);
      } catch (error) {
        const message = error instanceof Error ? error.message : String(error);
        this.failHarness(
          new Error(
            `Pi bridge emitted non-JSON stdout: ${message}${this.stderr ? `\nstderr: ${this.stderr}` : ""}`,
          ),
        );
        return;
      }
      if (frame.type === "event") {
        this.events.push(frame);
        const remaining = [];
        for (const waiter of this.eventWaiters) {
          if (waiter.predicate(frame)) {
            clearTimeout(waiter.timeout);
            waiter.resolve(frame);
          } else {
            remaining.push(waiter);
          }
        }
        this.eventWaiters = remaining;
        return;
      }
      const pending = this.pending.get(frame.id);
      if (!pending) return;
      this.pending.delete(frame.id);
      clearTimeout(pending.timeout);
      if (frame.type === "error" || frame.ok === false) {
        pending.reject(new Error(frame.error?.message || "Pi bridge request failed."));
      } else {
        pending.resolve(frame.payload);
      }
    });
    this.child.stderr.setEncoding("utf8");
    this.child.stderr.on("data", (chunk) => {
      this.stderr += chunk;
    });
    activeClients.add(this);
  }

  failHarness(error) {
    for (const pending of this.pending.values()) {
      clearTimeout(pending.timeout);
      pending.reject(error);
    }
    this.pending.clear();
    for (const waiter of this.eventWaiters) {
      clearTimeout(waiter.timeout);
      waiter.reject(error);
    }
    this.eventWaiters = [];
  }

  request(id, type, payload = {}, timeoutMs = 10_000) {
    this.child.stdin.write(`${JSON.stringify({ id, type, payload })}\n`);
    return new Promise((resolve, reject) => {
      const timeout = setTimeout(() => {
        this.pending.delete(id);
        reject(new Error(`Timed out waiting for ${type}: ${this.stderr}`));
      }, timeoutMs);
      this.pending.set(id, { resolve, reject, timeout });
    });
  }

  send(id, type, payload = {}) {
    this.child.stdin.write(`${JSON.stringify({ id, type, payload })}\n`);
  }

  waitForEvent(predicate, timeoutMs = 5_000) {
    const existing = this.events.find(predicate);
    if (existing) return Promise.resolve(existing);
    return new Promise((resolve, reject) => {
      const waiter = {
        predicate,
        resolve,
        reject,
        timeout: setTimeout(() => {
          this.eventWaiters = this.eventWaiters.filter((candidate) => candidate !== waiter);
          reject(new Error(`Timed out waiting for Pi event: ${this.stderr}`));
        }, timeoutMs),
      };
      this.eventWaiters.push(waiter);
    });
  }

  async close() {
    activeClients.delete(this);
    for (const pending of this.pending.values()) {
      clearTimeout(pending.timeout);
      pending.reject(new Error("Pi bridge test client closed."));
    }
    this.pending.clear();
    this.child.stdin.end();
    if (!this.child.killed) this.child.kill();
  }

  async closeInputAndWait(timeoutMs = 3_000) {
    activeClients.delete(this);
    await new Promise((resolve, reject) => {
      const timeout = setTimeout(() => {
        this.child.kill();
        reject(new Error(`Bridge did not exit after stdin EOF: ${this.stderr}`));
      }, timeoutMs);
      this.child.once("exit", (code, signal) => {
        clearTimeout(timeout);
        resolve({ code, signal });
      });
      this.child.stdin.end();
    });
  }
}

afterEach(async () => {
  await Promise.all([...activeClients].map((client) => client.close()));
});

test("lists Pi-discovered project skills without Aether managed copies", async () => {
  const root = await mkdtemp(join(tmpdir(), "aether-skills-"));
  const workspace = join(root, "workspace");
  const agentDir = join(root, "agent");
  const projectSkill = join(workspace, ".agents", "skills", "review");
  const managedSkill = join(workspace, ".aether", "skills", "managed");
  await mkdir(projectSkill, { recursive: true });
  await mkdir(managedSkill, { recursive: true });
  await mkdir(agentDir, { recursive: true });
  await writeFile(
    join(projectSkill, "SKILL.md"),
    "---\nname: review\ndescription: Reviews code changes\n---\n",
  );
  await writeFile(
    join(managedSkill, "SKILL.md"),
    "---\nname: managed\ndescription: Already managed by Aether\n---\n",
  );
  const client = new BridgeClient({ HOME: root }, "dist/extension-bridge.mjs");
  try {
    const payload = await client.request("skills-1", "list_discovered_skills", {
      workspace_directory: workspace,
      agent_directory: agentDir,
      workspace_trusted: true,
    });
    assert.deepEqual(payload.skills.map((skill) => skill.name), ["review"]);
    assert.equal(payload.skills[0].file_path, join(projectSkill, "SKILL.md"));
  } finally {
    await client.close();
    await rm(root, { recursive: true, force: true });
  }
});

test("lists Pi extension packages from an isolated agent directory", async () => {
  const home = await mkdtemp(join(tmpdir(), "aether-pi-packages-"));
  const client = new BridgeClient(
    { HOME: home, USERPROFILE: home },
    "dist/extension-bridge.mjs",
  );
  try {
    const result = await client.request("packages-list", "list_extension_packages");
    assert.deepEqual(result.packages, []);
    await assert.rejects(
      client.request("packages-invalid", "install_extension_package", {
        source: "https://example.com/extension.zip",
      }),
      /npm: source/,
    );
  } finally {
    await client.close();
    await rm(home, { recursive: true, force: true });
  }
});

test("lists healthy packages alongside interrupted installs without accessing npm", async () => {
  for (const bridgePath of ["dist/bridge.mjs", "dist/extension-bridge.mjs"]) {
    const home = await mkdtemp(join(tmpdir(), "aether-interrupted-packages-"));
    const agentDirectory = join(home, ".pi", "agent");
    const healthy = join(agentDirectory, "npm", "node_modules", "aether-healthy");
    const broken = join(agentDirectory, "npm", "node_modules", "aether-broken");
    await mkdir(healthy, { recursive: true });
    await mkdir(broken, { recursive: true });
    await writeFile(join(healthy, "package.json"), JSON.stringify({ name: "aether-healthy", version: "1.0.0", pi: { extensions: ["index.js"] } }));
    await writeFile(join(healthy, "index.js"), "export default () => {};\n");
    await writeFile(join(broken, "package.json"), "{interrupted");
    await writeFile(join(agentDirectory, "settings.json"), JSON.stringify({ packages: ["npm:aether-missing", "npm:aether-broken", "npm:aether-healthy"] }));
    // No offline flag: a read must skip missing packages even with networking enabled.
    const client = new BridgeClient({ HOME: home, USERPROFILE: home, npm_config_registry: "http://127.0.0.1:1" }, bridgePath);
    try {
      const result = await client.request("recover-list", "list_extension_packages");
      assert.equal(result.packages.length, 3);
      const entry = result.packages.find((entry) => entry.name === "aether-healthy");
      assert.equal(entry.version, "1.0.0");
      assert.equal(entry.extension_count, 1);
      assert.equal(client.stderr.includes("npm ERR"), false);
    } finally {
      await client.close();
      await rm(home, { recursive: true, force: true });
    }
  }
});

test("reports corrupt package settings instead of an empty installed list", async () => {
  for (const bridgePath of ["dist/bridge.mjs", "dist/extension-bridge.mjs"]) {
    const home = await mkdtemp(join(tmpdir(), "aether-corrupt-packages-"));
    const agentDirectory = join(home, ".pi", "agent");
    await mkdir(agentDirectory, { recursive: true });
    await writeFile(join(agentDirectory, "settings.json"), "{interrupted");
    const client = new BridgeClient({ HOME: home, USERPROFILE: home }, bridgePath);
    try {
      await assert.rejects(client.request("corrupt-list", "list_extension_packages"));
      assert.equal(await readFile(join(agentDirectory, "settings.json"), "utf8"), "{interrupted");
    } finally {
      await client.close();
      await rm(home, { recursive: true, force: true });
    }
  }
});

test("keeps npm install output off both bridge protocol streams", async () => {
  for (const bridgePath of ["dist/bridge.mjs", "dist/extension-bridge.mjs"]) {
    const home = await mkdtemp(join(tmpdir(), "aether-package-output-"));
    const packageDirectory = join(home, "extension-package");
    await mkdir(packageDirectory, { recursive: true });
    await writeFile(
      join(packageDirectory, "package.json"),
      JSON.stringify({
        name: "aether-protocol-output-test",
        version: "1.0.0",
        description: "Local package used to verify protocol output isolation",
      }),
      "utf8",
    );
    const client = new BridgeClient(
      {
        HOME: home,
        USERPROFILE: home,
        PI_OFFLINE: "1",
        npm_config_audit: "false",
        npm_config_fund: "false",
        npm_config_update_notifier: "false",
      },
      bridgePath,
    );
    try {
      const source = `npm:aether-protocol-output-test@file:${packageDirectory}`;
      const result = await client.request(
        `package-install-${bridgePath}`,
        "install_extension_package",
        { source },
        30_000,
      );

      assert.equal(result.installed, true);
      assert.equal(result.source, source);
      assert.equal(result.packages.length, 1);
      assert.equal(result.packages[0].name, "aether-protocol-output-test");
      const phases = client.events.filter((event) => event.event === "extension_package_progress").map((event) => event.payload.phase);
      assert.deepEqual(phases, ["installing", "saving", "reloading", "refreshing"]);
      const persisted = JSON.parse(await readFile(join(home, ".pi", "agent", "settings.json"), "utf8"));
      assert.deepEqual(persisted.packages, [source]);
      // Close immediately after the response; a fresh runtime must see the package.
      await client.close();
      const restarted = new BridgeClient({ HOME: home, USERPROFILE: home, PI_OFFLINE: "1" }, bridgePath);
      try {
        const listed = await restarted.request("after-restart", "list_extension_packages");
        assert.equal(listed.packages[0].source, source);
      } finally {
        await restarted.close();
      }

    } finally {
      await client.close();
      await rm(home, { recursive: true, force: true });
    }
  }
});

test("removes extension packages without reloading their code", async () => {
  const home = await mkdtemp(join(tmpdir(), "aether-remove-package-"));
  const agentDirectory = join(home, ".pi", "agent");
  const packageDirectory = join(
    agentDirectory,
    "npm",
    "node_modules",
    "aether-remove-test",
  );
  await mkdir(packageDirectory, { recursive: true });
  await writeFile(
    join(agentDirectory, "settings.json"),
    JSON.stringify({ packages: ["npm:aether-remove-test"] }),
    "utf8",
  );
  await writeFile(
    join(packageDirectory, "package.json"),
    JSON.stringify({
      name: "aether-remove-test",
      version: "1.0.0",
      aether: { extensions: ["./broken.ts"] },
    }),
    "utf8",
  );
  await writeFile(
    join(packageDirectory, "broken.ts"),
    "export default (aether) => aether.registerSettings({ id: 'old', title: 'Old', sections: [] });\n",
    "utf8",
  );

  const client = new BridgeClient({
    HOME: home,
    USERPROFILE: home,
    PI_OFFLINE: "1",
  });
  try {
    const result = await client.request("package-remove", "remove_extension_package", {
      source: "npm:aether-remove-test",
    });
    assert.equal(result.removed, true);
    assert.equal(Object.hasOwn(result, "reload"), false);
    assert.deepEqual(result.packages, []);
  } finally {
    await client.close();
    await rm(home, { recursive: true, force: true });
  }
});

test("reports Native Mod entrypoints for installed npm packages", async () => {
  const home = await mkdtemp(join(tmpdir(), "aether-native-package-"));
  const agentDirectory = join(home, ".pi", "agent");
  const packageDirectory = join(
    agentDirectory,
    "npm",
    "node_modules",
    "aether-native-test",
  );
  await mkdir(packageDirectory, { recursive: true });
  await writeFile(
    join(agentDirectory, "settings.json"),
    JSON.stringify({ packages: ["npm:aether-native-test"] }),
    "utf8",
  );
  await writeFile(
    join(packageDirectory, "package.json"),
    JSON.stringify({
      name: "aether-native-test",
      version: "1.0.0",
      aether: {
        native: {
          classpath: ["./mod.dex"],
          entrypoints: [],
          entrypoint: "example.FallbackMod",
        },
      },
    }),
    "utf8",
  );

  const client = new BridgeClient({
    HOME: home,
    USERPROFILE: home,
    PI_OFFLINE: "1",
  });
  try {
    const result = await client.request(
      "native-packages-list",
      "list_extension_packages",
    );
    assert.equal(result.packages.length, 1);
    assert.equal(result.packages[0].source, "npm:aether-native-test");
    assert.equal(result.packages[0].native_entrypoint_count, 1);
  } finally {
    await client.close();
    await rm(home, { recursive: true, force: true });
  }
});

test("loads Aether UI extensions, renders native trees, runs actions, and intercepts events", async () => {
  const home = await mkdtemp(join(tmpdir(), "aether-app-extensions-"));
  const extensionDirectory = join(home, ".aether", "extensions", "demo");
  await mkdir(extensionDirectory, { recursive: true });
  await writeFile(
    join(extensionDirectory, "package.json"),
    JSON.stringify({
      name: "aether-demo",
      version: "1.0.0",
      aether: { extensions: ["./index.ts"] },
    }),
    "utf8",
  );
  await writeFile(
    join(extensionDirectory, "index.ts"),
    `
import { defineAetherExtension, ui } from "@aether/extension-api";

let removeFetchToolTitle = () => {};

export default defineAetherExtension((aether) => {
  aether.registerAction("increment", async () => {
    const count = aether.storage.get("count", 0) + 1;
    aether.storage.set("count", count);
    await aether.host.invoke("app.notify", { message: "count=" + count });
    return { count };
  });
  aether.registerSurface("chat.composer.top", {
    id: "counter",
    render: ({ storage, draft_input }) =>
      ui.card([
        ui.text("Count " + (storage.count ?? 0)),
        ui.text("Draft " + (draft_input ?? "")),
        ui.button("Increment", "increment"),
      ]),
  });
  aether.registerComponent("chat.composer.actionTray", {
    id: "tray-wrapper",
    mode: "wrap",
    render: () => ui.card([
      ui.text("Wrapped tray"),
      ui.core(),
    ]),
  });
  aether.registerAction("settings:preferences:enabled", ({ value }) => {
    aether.storage.set("settings:preferences:enabled", value === true);
    return { customSettingsAction: true };
  });
  aether.registerSettings({
    id: "preferences",
    title: "Preferences",
    sections: [{
      title: "General",
      settings: [{ id: "enabled", label: "Enabled", type: "toggle", default: true }],
    }],
  });
  aether.registerSettings({
    id: "secondary",
    title: "Secondary",
    order: 1,
    sections: [{
      settings: [{ id: "enabled", label: "Enabled", type: "toggle", default: true }],
    }],
  });
  aether.registerComposerMenuItem({ id: "run", title: "Run demo", action: "run" });
  aether.registerMessageType({ type: "demo", render: ({ message }) => ui.text(String(message.text ?? "")) });
  aether.registerToolTitle("web_search", "Searching the web", "Searched the web", 200);
  removeFetchToolTitle = aether.registerToolTitle("fetch_content", "Fetching content", "Fetched content");
  aether.registerAction("remove-fetch-title", () => {
    removeFetchToolTitle();
    return { removed: true };
  });
  aether.registerAction("list-skills", async () =>
    aether.services.invoke("skills", "list"));
  aether.on("before_send", ({ text }) => ({ text: "[ext] " + text }));
  aether.intercept("chat.new", ({ selected_skill_ids }) => ({
    selected_skill_ids,
    intercepted: true,
  }));
});
`,
    "utf8",
  );

  const client = new BridgeClient(
    { HOME: home, USERPROFILE: home },
    "dist/extension-bridge.mjs",
  );
  try {
    const loaded = await client.request("aether-load", "reload_aether_extensions", {
      context: { draft_input: "hello" },
    });
    assert.equal(loaded.snapshot.extensions.length, 1);
    assert.equal(loaded.snapshot.surfaces[0].slot, "chat.composer.top");
    assert.equal(loaded.snapshot.surfaces[0].tree.children[0].text, "Count 0");
    assert.equal(loaded.snapshot.components[0].target, "chat.composer.actionTray");
    assert.equal(loaded.snapshot.components[0].mode, "wrap");
    assert.equal(loaded.snapshot.components[0].tree.children[1].type, "core");
    assert.equal(loaded.snapshot.pages, undefined);
    assert.equal(loaded.snapshot.settings[0].title, "Preferences");
    assert.equal(loaded.snapshot.settings[0].sections[0].settings[0].id, "enabled");
    assert.equal(loaded.snapshot.settings[1].title, "Secondary");
    assert.equal(loaded.snapshot.composer_menu_items[0].title, "Run demo");
    assert.equal(loaded.snapshot.message_types[0].type, "demo");
    assert.deepEqual(
      loaded.snapshot.tool_titles.map(({ tool_name, running_title, completed_title, priority }) => ({
        tool_name,
        running_title,
        completed_title,
        priority,
      })),
      [
        { tool_name: "fetch_content", running_title: "Fetching content", completed_title: "Fetched content", priority: 100 },
        { tool_name: "web_search", running_title: "Searching the web", completed_title: "Searched the web", priority: 200 },
      ],
    );
    assert.deepEqual(loaded.snapshot.event_names, ["before_send", "operation:chat.new"]);

    const settingsResult = await client.request(
      "aether-settings-action",
      "invoke_aether_extension_action",
      {
        extension_id: loaded.snapshot.extensions[0].id,
        action: "settings:preferences:enabled",
        args: { value: false },
        context: {},
      },
    );
    assert.equal(settingsResult.result.customSettingsAction, true);
    assert.equal(settingsResult.snapshot.settings[0].sections[0].settings[0].value, false);
    assert.equal(settingsResult.snapshot.settings[1].sections[0].settings[0].value, true);

    const removedTitle = await client.request(
      "aether-remove-title-action",
      "invoke_aether_extension_action",
      {
        extension_id: loaded.snapshot.extensions[0].id,
        action: "remove-fetch-title",
        args: {},
        context: {},
      },
    );
    assert.equal(removedTitle.result.removed, true);
    assert.deepEqual(
      removedTitle.snapshot.tool_titles.map(({ tool_name }) => tool_name),
      ["web_search"],
    );

    const disabled = await client.request("aether-disabled", "reload_aether_extensions", {
      disabled_extension_paths: [extensionDirectory],
      context: { draft_input: "hello" },
    });
    assert.deepEqual(disabled.snapshot.extensions, []);
    assert.deepEqual(disabled.snapshot.surfaces, []);
    assert.deepEqual(disabled.snapshot.tool_titles, []);

    await client.request("aether-reenabled", "reload_aether_extensions", {
      disabled_extension_paths: [],
      disabled_package_sources: [],
      context: { draft_input: "hello" },
    });

    const actionPromise = client.request("aether-action", "invoke_aether_extension_action", {
      extension_id: loaded.snapshot.extensions[0].id,
      action: "increment",
      args: {},
      context: { draft_input: "hello" },
    });
    const hostCall = await client.waitForEvent(
      (frame) => frame.id === "aether-action" && frame.event === "aether_host_call",
    );
    assert.equal(hostCall.payload.method, "app.notify");
    await client.request("aether-host-result", "aether_host_result", {
      call_id: hostCall.payload.call_id,
      ok: true,
      result: { notified: true },
    });
    const actionResult = await actionPromise;
    assert.equal(actionResult.result.count, 1);
    assert.equal(actionResult.snapshot.surfaces[0].tree.children[0].text, "Count 1");

    const servicePromise = client.request("aether-service-action", "invoke_aether_extension_action", {
      extension_id: loaded.snapshot.extensions[0].id,
      action: "list-skills",
      args: {},
      context: {},
    });
    const serviceCall = await client.waitForEvent(
      (frame) => frame.id === "aether-service-action" && frame.event === "aether_host_call",
    );
    assert.equal(serviceCall.payload.method, "service.invoke");
    assert.equal(serviceCall.payload.args.service, "skills");
    assert.equal(serviceCall.payload.args.method, "list");
    await client.request("aether-service-host-result", "aether_host_result", {
      call_id: serviceCall.payload.call_id,
      ok: true,
      result: { skills: [] },
    });
    const serviceResult = await servicePromise;
    assert.deepEqual(serviceResult.result, { skills: [] });

    const eventResult = await client.request("aether-event", "dispatch_aether_extension_event", {
      event: "before_send",
      data: { text: "ship it" },
      context: {},
    });
    assert.equal(eventResult.handled, true);
    assert.equal(eventResult.cancelled, false);
    assert.equal(eventResult.payload.text, "[ext] ship it");
  } finally {
    await client.close();
    await rm(home, { recursive: true, force: true });
  }
});

test("keeps the last working Aether runtime when a reload factory fails", async () => {
  const home = await mkdtemp(join(tmpdir(), "aether-atomic-reload-"));
  const extensionDirectory = join(home, ".aether", "extensions", "atomic");
  const extensionPath = join(extensionDirectory, "index.ts");
  await mkdir(extensionDirectory, { recursive: true });
  await writeFile(
    join(extensionDirectory, "package.json"),
    JSON.stringify({
      name: "aether-atomic",
      version: "1.0.0",
      aether: { extensions: ["./index.ts"] },
    }),
    "utf8",
  );
  await writeFile(
    extensionPath,
    `
import { defineAetherExtension, ui } from "@baimoqilin/aether-extension-api";

export default defineAetherExtension((aether) => {
  aether.registerSurface("chat.composer.top", {
    id: "stable",
    render: () => ui.text("stable runtime"),
  });
  aether.registerAction("version", () => ({ version: "stable" }));
});
`,
    "utf8",
  );

  const client = new BridgeClient({ HOME: home, USERPROFILE: home });
  try {
    const loaded = await client.request(
      "atomic-load",
      "reload_aether_extensions",
    );
    const extensionId = loaded.snapshot.extensions[0].id;
    assert.equal(loaded.reloaded, true);
    assert.equal(loaded.snapshot.surfaces[0].tree.text, "stable runtime");

    await writeFile(
      extensionPath,
      `
import { defineAetherExtension, ui } from "@aether/extension-api";

export default defineAetherExtension((aether) => {
  aether.registerSurface("chat.composer.top", {
    id: "partial",
    render: () => ui.text("partial runtime"),
  });
  throw new Error("candidate failed after registration");
});
`,
      "utf8",
    );

    const rejected = await client.request(
      "atomic-reload-failed",
      "reload_aether_extensions",
    );
    assert.equal(rejected.reloaded, false);
    assert.match(rejected.errors[0].error, /candidate failed after registration/);
    assert.equal(rejected.snapshot.extensions[0].id, extensionId);
    assert.deepEqual(
      rejected.snapshot.surfaces.map((surface) => surface.id),
      [`${extensionId}:stable`],
    );
    assert.equal(rejected.snapshot.surfaces[0].tree.text, "stable runtime");

    const action = await client.request(
      "atomic-old-action",
      "invoke_aether_extension_action",
      {
        extension_id: extensionId,
        action: "version",
        args: {},
      },
    );
    assert.deepEqual(action.result, { version: "stable" });
  } finally {
    await client.close();
    await rm(home, { recursive: true, force: true });
  }
});

test("installs dependencies for bundled Aether packages before loading them", async () => {
  const home = await mkdtemp(join(tmpdir(), "aether-preinstalled-deps-"));
  const packageDirectory = join(home, ".aether", "extensions", "dependency-test");
  const binDirectory = join(home, "bin");
  const npmLog = join(home, "npm.log");
  await mkdir(packageDirectory, { recursive: true });
  await mkdir(binDirectory, { recursive: true });
  await writeFile(
    join(packageDirectory, "package.json"),
    JSON.stringify({
      name: "dependency-test",
      version: "1.0.0",
      dependencies: { "fixture-dependency": "1.0.0" },
      aether: { extensions: ["./index.ts"] },
    }),
    "utf8",
  );
  await writeFile(
    join(packageDirectory, "index.ts"),
    `export default (aether) => aether.registerAction("loaded", () => ({ loaded: true }));\n`,
    "utf8",
  );
  // Simulate an interrupted install. A bare node_modules directory must not be
  // mistaken for a complete dependency tree.
  await mkdir(join(packageDirectory, "node_modules"), { recursive: true });
  await writeFile(
    join(binDirectory, "npm"),
    `#!/bin/sh\nprintf '%s\\n' "$*" >> "$AETHER_TEST_NPM_LOG"\nmkdir -p node_modules\n`,
    { encoding: "utf8", mode: 0o755 },
  );

  const client = new BridgeClient({
    HOME: home,
    USERPROFILE: home,
    PATH: `${binDirectory}:${process.env.PATH ?? ""}`,
    AETHER_TEST_NPM_LOG: npmLog,
  });
  try {
    const first = await client.request("dependency-load", "reload_aether_extensions");
    assert.equal(first.reloaded, true);
    assert.equal(first.snapshot.extensions.length, 1);
    assert.match(await readFile(npmLog, "utf8"), /^install /m);
    assert.ok(await readFile(join(packageDirectory, "node_modules", ".aether-install-complete"), "utf8"));

    await client.request("dependency-reload", "reload_aether_extensions");
    assert.equal((await readFile(npmLog, "utf8")).trim().split("\n").length, 1);

    const manifestPath = join(packageDirectory, "package.json");
    const updatedManifest = JSON.parse(await readFile(manifestPath, "utf8"));
    updatedManifest.dependencies["second-fixture-dependency"] = "2.0.0";
    await writeFile(manifestPath, JSON.stringify(updatedManifest), "utf8");
    await client.request("dependency-update", "reload_aether_extensions");
    assert.equal((await readFile(npmLog, "utf8")).trim().split("\n").length, 2);
  } finally {
    await client.close();
    await rm(home, { recursive: true, force: true });
  }
});

test("does not let one broken Aether extension block unrelated reload operations", async () => {
  const home = await mkdtemp(join(tmpdir(), "aether-broken-extension-"));
  const root = join(home, ".aether", "extensions");
  const broken = join(root, "broken");
  const healthy = join(root, "healthy");
  await mkdir(broken, { recursive: true });
  await writeFile(
    join(broken, "package.json"),
    JSON.stringify({ name: "broken", aether: { extensions: ["./index.ts"] } }),
    "utf8",
  );
  await writeFile(join(broken, "index.ts"), `export default () => { throw new Error("broken extension"); };\n`, "utf8");

  const client = new BridgeClient({ HOME: home, USERPROFILE: home });
  try {
    const blocked = await client.request("broken-only", "reload_all_extensions");
    assert.equal(blocked.succeeded, true);
    assert.equal(blocked.aether_reload.reloaded, false);
    assert.match(blocked.aether_reload.errors[0].error, /broken extension/);

    await mkdir(healthy, { recursive: true });
    await writeFile(
      join(healthy, "package.json"),
      JSON.stringify({ name: "healthy", aether: { extensions: ["./index.ts"] } }),
      "utf8",
    );
    await writeFile(
      join(healthy, "index.ts"),
      `import { ui } from "@aether/extension-api"; export default (aether) => aether.registerSurface("chat.composer.top", ui.text("healthy"));\n`,
      "utf8",
    );

    const recovered = await client.request("broken-with-healthy", "reload_all_extensions");
    assert.equal(recovered.succeeded, true);
    assert.equal(recovered.aether_reload.reloaded, true);
    assert.deepEqual(recovered.aether.extensions.map(({ name }) => name), ["healthy"]);
    assert.match(recovered.aether_reload.errors[0].error, /broken extension/);
  } finally {
    await client.close();
    await rm(home, { recursive: true, force: true });
  }
});

test("enforces Aether Script API compatibility ranges", async () => {
  const home = await mkdtemp(join(tmpdir(), "aether-api-range-"));
  const extensionDirectory = join(home, ".aether", "extensions", "api-range");
  const manifestPath = join(extensionDirectory, "package.json");
  await mkdir(extensionDirectory, { recursive: true });
  await writeFile(
    join(extensionDirectory, "index.ts"),
    `
import { defineAetherExtension } from "@aether/extension-api";
export default defineAetherExtension(() => {});
`,
    "utf8",
  );
  await writeFile(
    manifestPath,
    JSON.stringify({
      name: "aether-api-range",
      version: "1.0.0",
      aether: {
        api: { min: 3 },
        extensions: ["./index.ts"],
      },
    }),
    "utf8",
  );

  const client = new BridgeClient({ HOME: home, USERPROFILE: home });
  try {
    const incompatible = await client.request(
      "api-range-incompatible",
      "reload_aether_extensions",
    );
    assert.equal(incompatible.reloaded, false);
    assert.match(incompatible.errors[0].error, /API 3 or newer/);

    await writeFile(
      manifestPath,
      JSON.stringify({
        name: "aether-api-range",
        version: "1.0.0",
        aether: {
          api: { max: 1, allowNewer: true },
          extensions: ["./index.ts"],
        },
      }),
      "utf8",
    );
    const allowed = await client.request(
      "api-range-allow-newer",
      "reload_aether_extensions",
    );
    assert.equal(allowed.reloaded, true);
    assert.equal(allowed.snapshot.extensions.length, 1);
  } finally {
    await client.close();
    await rm(home, { recursive: true, force: true });
  }
});

test("reload_all_extensions honors Aether extension load filters", async () => {
  const home = await mkdtemp(join(tmpdir(), "aether-reload-all-filters-"));
  const extensionDirectory = join(home, ".aether", "extensions", "filtered");
  await mkdir(extensionDirectory, { recursive: true });
  await writeFile(
    join(extensionDirectory, "package.json"),
    JSON.stringify({
      name: "aether-filtered",
      version: "1.0.0",
      aether: { extensions: ["./index.ts"] },
    }),
    "utf8",
  );
  await writeFile(
    join(extensionDirectory, "index.ts"),
    `
import { defineAetherExtension } from "@aether/extension-api";
export default defineAetherExtension(() => {});
`,
    "utf8",
  );

  const client = new BridgeClient({ HOME: home, USERPROFILE: home });
  try {
    const disabled = await client.request(
      "reload-all-disabled",
      "reload_all_extensions",
      { disabled_extension_paths: [extensionDirectory] },
    );
    assert.equal(disabled.succeeded, true);
    assert.deepEqual(disabled.aether.extensions, []);

    const enabled = await client.request(
      "reload-all-enabled",
      "reload_all_extensions",
      {
        disabled_extension_paths: [],
        disabled_package_sources: [],
      },
    );
    assert.equal(enabled.succeeded, true);
    assert.equal(enabled.aether.extensions.length, 1);
  } finally {
    await client.close();
    await rm(home, { recursive: true, force: true });
  }
});

test("routes delayed Aether host calls through the persistent subscriber", async () => {
  const home = await mkdtemp(join(tmpdir(), "aether-background-host-"));
  const extensionDirectory = join(home, ".aether", "extensions", "background");
  await mkdir(extensionDirectory, { recursive: true });
  await writeFile(
    join(extensionDirectory, "package.json"),
    JSON.stringify({
      name: "aether-background",
      version: "1.0.0",
      aether: { extensions: ["./index.ts"] },
    }),
    "utf8",
  );
  await writeFile(
    join(extensionDirectory, "index.ts"),
    `
import { defineAetherExtension } from "@aether/extension-api";

export default defineAetherExtension((aether) => {
  aether.registerAction("schedule", () => {
    setTimeout(() => {
      void aether.host.invoke("app.notify", { message: "background" });
    }, 250);
    return { scheduled: true };
  });
});
`,
    "utf8",
  );

  const client = new BridgeClient({ HOME: home, USERPROFILE: home });
  try {
    const loaded = await client.request(
      "background-load",
      "reload_aether_extensions",
    );
    client.send("background-subscriber", "subscribe_aether_extensions");
    await client.waitForEvent(
      (frame) =>
        frame.id === "background-subscriber" &&
        frame.event === "aether_invalidated" &&
        frame.payload.subscribed === true,
    );

    const action = await client.request(
      "background-action",
      "invoke_aether_extension_action",
      {
        extension_id: loaded.snapshot.extensions[0].id,
        action: "schedule",
        args: {},
      },
    );
    assert.deepEqual(action.result, { scheduled: true });

    const hostCall = await client.waitForEvent(
      (frame) =>
        frame.id === "background-subscriber" &&
        frame.event === "aether_host_call" &&
        frame.payload.method === "app.notify",
    );
    assert.notEqual(hostCall.id, "background-action");
    await client.request("background-host-result", "aether_host_result", {
      call_id: hostCall.payload.call_id,
      ok: true,
      result: { notified: true },
    });
  } finally {
    await client.close();
    await rm(home, { recursive: true, force: true });
  }
});

test("exits promptly on stdin EOF while an Aether host call is pending", async () => {
  for (const bridgePath of ["dist/bridge.mjs", "dist/extension-bridge.mjs"]) {
    const home = await mkdtemp(join(tmpdir(), "aether-host-eof-"));
    const extensionDirectory = join(home, ".aether", "extensions", "pending-host");
    await mkdir(extensionDirectory, { recursive: true });
    await writeFile(
      join(extensionDirectory, "package.json"),
      JSON.stringify({
        name: "aether-pending-host",
        version: "1.0.0",
        aether: { extensions: ["./index.ts"] },
      }),
      "utf8",
    );
    await writeFile(
      join(extensionDirectory, "index.ts"),
      `
import { defineAetherExtension } from "@aether/extension-api";
export default defineAetherExtension((aether) => {
  aether.registerAction("notify", () => aether.host.invoke("app.notify", { message: "pending" }));
});
`,
      "utf8",
    );

    const client = new BridgeClient({ HOME: home, USERPROFILE: home }, bridgePath);
    try {
      const waitForEvent = async (stage, predicate) => {
        try {
          return await client.waitForEvent(predicate);
        } catch (error) {
          const events = client.events.map((frame) => `${frame.id}:${frame.event}`).join(", ");
          throw new Error(`${bridgePath}: ${stage}; events=${events}`, { cause: error });
        }
      };
      const loaded = await client.request("eof-load", "reload_aether_extensions");
      client.send("eof-subscriber", "subscribe_aether_extensions");
      await waitForEvent("subscription",
        (frame) => frame.id === "eof-subscriber" && frame.event === "aether_invalidated" && frame.payload.subscribed,
      );
      client.send("eof-action", "invoke_aether_extension_action", {
        extension_id: loaded.snapshot.extensions[0].id,
        action: "notify",
        args: {},
      });
      await waitForEvent("host call",
        (frame) => frame.event === "aether_host_call",
      );

      await client.closeInputAndWait();
    } finally {
      await client.close();
      await rm(home, { recursive: true, force: true });
    }
  }
});

function fauxConfig(overrides = {}) {
  return {
    provider_type: "faux",
    provider_config_id: "faux",
    pi_provider_id: "faux",
    pi_api: "faux",
    model_id: "faux-1",
    base_url: "http://localhost:0",
    reasoning: false,
    faux_response: "done",
    ...overrides,
  };
}

function turnPayload(sessionId, messages, config = fauxConfig(), hostTools = []) {
  return {
    session_id: sessionId,
    model_config: config,
    system_prompt: "Use the supplied tools when needed.",
    workspace_directory: process.cwd(),
    messages,
    host_tools: hostTools,
    reasoning: "off",
  };
}

function userMessage(text) {
  return { role: "user", content: [{ type: "text", text }] };
}

function writeSuccessfulChatCompletion(response, content, model) {
  response.writeHead(200, { "content-type": "text/event-stream" });
  response.write(`data: ${JSON.stringify({
    id: `chatcmpl-${model}`,
    object: "chat.completion.chunk",
    created: 1,
    model,
    choices: [{
      index: 0,
      delta: { role: "assistant", content },
      finish_reason: null,
    }],
  })}\n\n`);
  response.write(`data: ${JSON.stringify({
    id: `chatcmpl-${model}`,
    object: "chat.completion.chunk",
    created: 1,
    model,
    choices: [{ index: 0, delta: {}, finish_reason: "stop" }],
    usage: { prompt_tokens: 4, completion_tokens: 2, total_tokens: 6 },
  })}\n\n`);
  response.end("data: [DONE]\n\n");
}

function hostTool(name, executionMode = "parallel") {
  return {
    name,
    description: `Run ${name}.`,
    parameters: {
      type: "object",
      properties: {
        value: { type: "string" },
        optional_note: { type: "string" },
      },
      required: ["value"],
      additionalProperties: false,
    },
    execution_mode: executionMode,
  };
}

async function respondToHostTool(client, frame, id) {
  return client.request(id, "host_tool_result", {
    session_id: frame.payload.session_id,
    tool_request_id: frame.payload.tool_request_id,
    tool_call_id: frame.payload.tool_call_id,
    tool_name: frame.payload.tool_name,
    arguments_json: frame.payload.arguments_json,
    output_json: JSON.stringify({ ok: true, stdout: frame.payload.tool_name }),
    raw_output_json: JSON.stringify({ ok: true, stdout: frame.payload.tool_name }),
    is_error: false,
    content: [{ type: "text", text: JSON.stringify({ ok: true }) }],
  });
}

const RESPONSES_TEST_TURN_COUNT = 3;
const RESPONSES_TEST_PROMPT = "x".repeat(60_000);

function openAIResponseEvents(responseNumber) {
  const text = `answer-${responseNumber}`;
  const messageId = `msg_${responseNumber}`;
  return [
    {
      type: "response.output_item.added",
      item: {
        type: "message",
        id: messageId,
        role: "assistant",
        status: "in_progress",
        content: [],
      },
    },
    { type: "response.content_part.added", part: { type: "output_text", text: "" } },
    { type: "response.output_text.delta", delta: text },
    {
      type: "response.output_item.done",
      item: {
        type: "message",
        id: messageId,
        role: "assistant",
        status: "completed",
        content: [{ type: "output_text", text }],
      },
    },
    {
      type: "response.completed",
      response: {
        id: `resp_${responseNumber}`,
        status: "completed",
        usage: {
          input_tokens: 5,
          output_tokens: 3,
          input_tokens_details: { cached_tokens: 0 },
          output_tokens_details: { reasoning_tokens: 0 },
        },
      },
    },
  ];
}

async function createOpenAIResponsesServer() {
  const requests = [];
  let responseCount = 0;
  const server = createServer((request, response) => {
    const chunks = [];
    request.on("data", (chunk) => chunks.push(chunk));
    request.on("end", () => {
      const body = JSON.parse(Buffer.concat(chunks).toString("utf8"));
      requests.push({ url: request.url, body });
      responseCount += 1;
      response.writeHead(200, { "content-type": "text/event-stream" });
      for (const event of openAIResponseEvents(responseCount)) {
        response.write(`data: ${JSON.stringify(event)}\n\n`);
      }
      response.end("data: [DONE]\n\n");
    });
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  const address = server.address();
  assert.ok(address && typeof address === "object");
  return {
    requests,
    baseUrl: `http://127.0.0.1:${address.port}/v1`,
    close: () => new Promise((resolve) => server.close(resolve)),
  };
}

function fetchRedirectEnvironment(targetBaseUrl, hostnames) {
  const preloadSource = `
const targetOrigin = process.env.AETHER_TEST_REDIRECT_ORIGIN;
if (!targetOrigin) throw new Error("AETHER_TEST_REDIRECT_ORIGIN is required.");
const hostnames = new Set(process.env.AETHER_TEST_REDIRECT_HOSTNAMES.split(","));
const originalFetch = globalThis.fetch;
globalThis.fetch = (input, init) => {
  const rawUrl = typeof input === "string" || input instanceof URL ? String(input) : input.url;
  const url = new URL(rawUrl);
  if (!hostnames.has(url.hostname)) return originalFetch(input, init);
  return originalFetch(new URL(url.pathname + url.search, targetOrigin), init);
};
`;
  const preloadSpecifier = `data:text/javascript,${encodeURIComponent(preloadSource)}`;
  return {
    AETHER_TEST_REDIRECT_ORIGIN: new URL(targetBaseUrl).origin,
    AETHER_TEST_REDIRECT_HOSTNAMES: hostnames.join(","),
    NODE_OPTIONS: `${process.env.NODE_OPTIONS ?? ""} --import=${preloadSpecifier}`.trim(),
  };
}

function openAIResponsesModelConfig(baseUrl, overrides = {}) {
  return {
    provider_type: "builtin",
    provider_config_id: "responses-test",
    pi_provider_id: "openai",
    pi_api: "builtin",
    model_id: "gpt-5.6-sol",
    base_url: baseUrl,
    api_key: "secret-key",
    reasoning: true,
    context_window: 128_000,
    max_tokens: 16_384,
    max_retries: 0,
    ...overrides,
  };
}

async function runResponsesTurns(client, sessionId, modelConfig, sessionDirectory) {
  for (let turn = 1; turn <= RESPONSES_TEST_TURN_COUNT; turn += 1) {
    await client.request(
      `${sessionId}-turn-${turn}`,
      "run_turn",
      {
        ...turnPayload(
          sessionId,
          [userMessage(`turn ${turn}: ${RESPONSES_TEST_PROMPT}`)],
          modelConfig,
        ),
        workspace_directory: sessionDirectory,
        session_directory: sessionDirectory,
        max_retries: 0,
      },
      20_000,
    );
  }
}

test("reports pinned bridge and Pi versions", async () => {
  for (const bridgePath of ["dist/bridge.mjs", "dist/extension-bridge.mjs"]) {
    const client = new BridgeClient({}, bridgePath);
    const ping = await client.request("ping-1", "ping");

    assert.equal(ping.bridge_version, "2.0.0-alpha.0");
    assert.equal(ping.pi_ai_version, "1.11.0");
    assert.equal(ping.pi_agent_core_version, "1.11.0");
    assert.equal(ping.pi_coding_agent_version, "1.11.0");
    assert.match(ping.node_version, /^v\d+\./);
  }
});

test("loads source-compatible Pi TypeScript extensions and runs their tools", async (t) => {
  const workspace = await mkdtemp(join(tmpdir(), "aether-pi-extension-"));
  t.after(() => rm(workspace, { recursive: true, force: true }));
  const extensionDirectory = join(workspace, ".pi", "extensions");
  await mkdir(extensionDirectory, { recursive: true });
  await writeFile(
    join(extensionDirectory, "echo.ts"),
    `
import type { ExtensionAPI } from "@mariozechner/pi-coding-agent";
import { Type } from "typebox";

export default function (pi: ExtensionAPI) {
  let started = false;
  pi.on("session_start", () => { started = true; });
  pi.registerTool({
    name: "extension_echo",
    label: "Extension Echo",
    description: "Echo text through a Pi extension.",
    parameters: Type.Object({ text: Type.String() }),
    async execute(_id, params) {
      return {
        content: [{ type: "text", text: \`extension:\${params.text}:started=\${started}\` }],
        details: {},
      };
    },
  });
}
`,
    "utf8",
  );

  const client = new BridgeClient();
  const run = client.request(
    "extension-turn",
    "run_turn",
    {
      ...turnPayload(
        "session-extension",
        [userMessage("use the extension")],
        fauxConfig({
          faux_response: "extension finished",
          faux_tool_calls: [
            { id: "extension-call", name: "extension_echo", arguments: { text: "hello" } },
          ],
        }),
      ),
      workspace_directory: workspace,
    },
  );
  const toolEnd = await client.waitForEvent(
    (frame) =>
      frame.id === "extension-turn" &&
      frame.event === "tool_call_end" &&
      frame.payload.name === "extension_echo",
  );
  assert.equal(toolEnd.payload.output_json, "extension:hello:started=true");
  const completion = await run;
  assert.equal(completion.assistant_text, "extension finished");
  // The turn total must sum every request: the tool call round trip plus the
  // final answer.
  assert.equal(completion.usage.request_count, 2);
  assert.ok(completion.usage.total_tokens > 0);
  assert.ok(completion.usage.output_duration_ms >= 0);

  const listed = await client.request("extension-list", "list_extensions", {
    session_id: "session-extension",
  });
  assert.equal(listed.custom_tui_supported, false);
  assert.ok(listed.extension_paths.some((extensionPath) => extensionPath.endsWith("echo.ts")));
  assert.ok(listed.tools.some((tool) => tool.name === "extension_echo"));
});

test("loads TypeBox extensions from the standalone bridge bundle", async (t) => {
  const root = await mkdtemp(join(tmpdir(), "aether-standalone-bridge-"));
  t.after(() => rm(root, { recursive: true, force: true }));
  const bridgePath = join(root, "bridge.mjs");
  const workspace = join(root, "workspace");
  const extensionDirectory = join(workspace, ".pi", "extensions");
  await mkdir(extensionDirectory, { recursive: true });
  await copyFile(join(process.cwd(), "dist", "bridge.mjs"), bridgePath);
  await writeFile(
    join(extensionDirectory, "standalone.ts"),
    `
import { Type } from "typebox";
export default (pi) => pi.registerTool({
  name: "standalone_tool",
  label: "Standalone Tool",
  description: "Loaded without a neighboring node_modules directory.",
  parameters: Type.Object({}),
  async execute() { return { content: [{ type: "text", text: "ok" }], details: {} }; },
});
`,
    "utf8",
  );

  const client = new BridgeClient({}, bridgePath, root);
  try {
    await client.request("standalone-turn", "run_turn", {
      ...turnPayload("session-standalone", [userMessage("start")]),
      workspace_directory: workspace,
    });
    const listed = await client.request("standalone-list", "list_extensions", {
      session_id: "session-standalone",
    });
    assert.deepEqual(listed.errors, []);
    assert.ok(listed.tools.some((tool) => tool.name === "standalone_tool"));
  } finally {
    await client.close();
  }
});

test("reloads Pi extensions atomically for an existing harness session", async (t) => {
  const workspace = await mkdtemp(join(tmpdir(), "aether-pi-reload-"));
  t.after(() => rm(workspace, { recursive: true, force: true }));
  const extensionDirectory = join(workspace, ".pi", "extensions");
  const extensionPath = join(extensionDirectory, "reloadable.ts");
  await mkdir(extensionDirectory, { recursive: true });

  const source = (version) => `
import type { ExtensionAPI } from "@earendil-works/pi-coding-agent";
import { Type } from "typebox";
export default function (pi: ExtensionAPI) {
  pi.registerCommand("extension-version", {
    description: "Active extension version: ${version}",
    async handler() {},
  });
  pi.registerTool({
    name: "reloadable_echo",
    label: "Reloadable Echo",
    description: "Return the active extension version.",
    parameters: Type.Object({}),
    async execute() {
      return { content: [{ type: "text", text: "${version}" }], details: {} };
    },
  });
}
`;
  await writeFile(extensionPath, source("v1"), "utf8");

  const client = new BridgeClient();
  await client.request(
    "reload-create",
    "run_turn",
    {
      ...turnPayload("session-reload", [userMessage("start")]),
      workspace_directory: workspace,
    },
  );
  await writeFile(extensionPath, source("v2"), "utf8");
  const reload = await client.request("reload-request", "reload_extensions", {
    session_id: "session-reload",
  });
  assert.equal(reload.reloaded, true);
  assert.equal(reload.scheduled, false);
  assert.deepEqual(reload.errors, []);
  assert.ok(
    reload.commands.some(
      (command) =>
        command.name === "extension-version" &&
        command.description === "Active extension version: v2",
    ),
  );
  const invoked = await client.request("reload-command", "invoke_extension_command", {
    session_id: "session-reload",
    command: "/extension-version",
  });
  assert.equal(invoked.invoked, true);
});

test("recreates existing sessions after disabling a Pi extension", async (t) => {
  const workspace = await mkdtemp(join(tmpdir(), "aether-pi-disable-"));
  t.after(() => rm(workspace, { recursive: true, force: true }));
  const extensionDirectory = join(workspace, ".pi", "extensions");
  await mkdir(extensionDirectory, { recursive: true });
  await writeFile(
    join(extensionDirectory, "disable-me.ts"),
    `
export default function (pi) {
  pi.registerCommand("disable-me", { description: "Disable me", async handler() {} });
}
`,
    "utf8",
  );

  const client = new BridgeClient();
  await client.request(
    "disable-create",
    "run_turn",
    {
      ...turnPayload("session-disable", [userMessage("start")]),
      workspace_directory: workspace,
    },
  );
  const before = await client.request("disable-list-before", "list_extensions", {
    session_id: "session-disable",
  });
  assert.ok(before.commands.some((command) => command.name === "disable-me"));

  const reload = await client.request("disable-reload", "reload_all_extensions", {
    disabled_extension_paths: [extensionDirectory],
    disabled_package_sources: [],
  });
  assert.equal(reload.sessions[0].recreated_on_next_use, true);

  await client.request(
    "disable-recreate",
    "run_turn",
    {
      ...turnPayload("session-disable", [userMessage("continue")]),
      workspace_directory: workspace,
      disabled_extension_paths: [extensionDirectory],
      disabled_package_sources: [],
    },
  );
  const after = await client.request("disable-list-after", "list_extensions", {
    session_id: "session-disable",
  });
  assert.ok(after.commands.every((command) => command.name !== "disable-me"));
});

test("recreates a reused session when a new Pi extension becomes discoverable", async (t) => {
  const workspace = await mkdtemp(join(tmpdir(), "aether-pi-extension-discovery-"));
  t.after(() => rm(workspace, { recursive: true, force: true }));
  const extensionDirectory = join(workspace, ".pi", "extensions");
  await mkdir(extensionDirectory, { recursive: true });

  const client = new BridgeClient();
  try {
    await client.request("discovery-before", "run_turn", {
      ...turnPayload("session-discovery", [userMessage("start")]),
      workspace_directory: workspace,
    });
    await writeFile(
      join(extensionDirectory, "discovered.ts"),
      `
import { Type } from "typebox";
export default (pi) => pi.registerTool({
  name: "discovered_tool",
  label: "Discovered Tool",
  description: "A tool added after the session was created.",
  parameters: Type.Object({}),
  async execute() { return { content: [{ type: "text", text: "ok" }], details: {} }; },
});
`,
      "utf8",
    );
    const rerun = await client.request("discovery-after", "run_turn", {
      ...turnPayload("session-discovery", [userMessage("refresh")]),
      workspace_directory: workspace,
    });
    assert.equal(rerun.session_reused, false);
    const listed = await client.request("discovery-list", "list_extensions", {
      session_id: "session-discovery",
    });
    assert.ok(listed.tools.some((tool) => tool.name === "discovered_tool"));
  } finally {
    await client.close();
  }
});

test("runs text turns and reuses the persisted Pi assistant session", async () => {
  const client = new BridgeClient();
  const config = fauxConfig({ faux_response: "first answer" });
  const first = await client.request(
    "turn-1",
    "run_turn",
    turnPayload("session-persist", [userMessage("hello")], config),
  );
  assert.equal(first.assistant_text, "first answer");
  assert.equal(first.session_reused, false);

  const second = await client.request(
    "turn-2",
    "run_turn",
    turnPayload(
      "session-persist",
      [
        userMessage("hello"),
        {
          role: "assistant",
          content: [{ type: "text", text: first.assistant_text }],
          provider_payload: {
            piAssistantMessage: first.assistant_message,
            provider: first.provider,
            model: first.model,
          },
        },
        userMessage("continue"),
      ],
      config,
    ),
  );
  assert.equal(second.session_reused, true);
  assert.equal(second.assistant_text, "first answer");
});

test("closes AgentSession instances explicitly", async () => {
  const client = new BridgeClient();
  await client.request(
    "close-create",
    "run_turn",
    turnPayload("session-close", [userMessage("hello")]),
  );

  const closed = await client.request("close-session", "close_session", {
    session_id: "session-close",
  });
  assert.equal(closed.closed, true);
  await assert.rejects(
    client.request("close-follow-up", "follow_up", {
      session_id: "session-close",
      message: userMessage("still there?"),
    }),
    /Unknown Pi session/,
  );
});

test("rehydrates a persisted AgentSession before navigation", async (t) => {
  const home = await mkdtemp(join(tmpdir(), "aether-session-rehydrate-"));
  t.after(() => rm(home, { recursive: true, force: true }));
  const client = new BridgeClient({ HOME: home, USERPROFILE: home });
  const config = fauxConfig();
  const first = await client.request(
    "rehydrate-create",
    "run_turn",
    turnPayload("session-rehydrate", [userMessage("hello")], config),
  );
  await client.request("rehydrate-close", "close_session", {
    session_id: "session-rehydrate",
  });

  const navigation = await client.request("rehydrate-navigate", "navigate_session", {
    session_id: "session-rehydrate",
    entry_id: first.session_leaf_id,
    model_config: config,
    workspace_directory: process.cwd(),
    workspace_trusted: true,
  });

  assert.equal(navigation.session_id, "session-rehydrate");
  assert.equal(navigation.session_leaf_id, first.session_leaf_id);
});

test("retry and edit fork the API transcript after session recreation and preserve abandoned branches", async (t) => {
  const workspace = await mkdtemp(join(tmpdir(), "aether-retry-tree-"));
  t.after(() => rm(workspace, { recursive: true, force: true }));
  const requests = [];
  const server = createServer((request, response) => {
    const chunks = [];
    request.on("data", (chunk) => chunks.push(chunk));
    request.on("end", () => {
      requests.push(JSON.parse(Buffer.concat(chunks).toString("utf8")));
      writeSuccessfulChatCompletion(response, `answer-${requests.length}`, "branch-model");
    });
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const config = {
    provider_type: "openai_compatible", provider_config_id: "branch-test",
    pi_provider_id: "aether-branch-test", pi_api: "openai-completions",
    model_id: "branch-model", base_url: `http://127.0.0.1:${server.address().port}/v1`,
    api_key: "test-key", reasoning: false, max_retries: 0,
  };
  const client = new BridgeClient();
  const payload = (messages) => ({
    ...turnPayload(`retry-tree-${workspace.split("/").at(-1)}`, messages, config), workspace_directory: workspace,
  });
  const replies = [];
  for (let turn = 1; turn <= 5; turn++) {
    replies.push(await client.request(`original-${turn}`, "run_turn", payload([userMessage(`user-${turn}`)])));
  }
  const transcript = () => requests.at(-1).messages
    .filter((message) => message.role === "user" || message.role === "assistant")
    .map((message) => [message.role, typeof message.content === "string"
      ? message.content : message.content.map((part) => part.text ?? "").join("")]);
  // A cold bridge reopens navigation with fewer tools/skills than run_turn.
  // The real turn then recreates AgentSession from the same JSONL file.
  await client.request("cold-bridge", "close_session", { session_id: payload([]).session_id });
  await client.request("retry-fourth-branch", "navigate_session", {
    ...payload([]), entry_id: replies[2].session_leaf_id,
  });
  await client.request("retry-fourth", "run_turn", {
    ...payload([userMessage("user-4")]), skill_paths: [workspace],
    session_branch: { entry_id: replies[2].session_leaf_id },
  });
  assert.deepEqual(transcript(), [
    ["user", "user-1"], ["assistant", "answer-1"],
    ["user", "user-2"], ["assistant", "answer-2"],
    ["user", "user-3"], ["assistant", "answer-3"], ["user", "user-4"],
  ]);
  await client.request("restore-original-branch", "navigate_session", {
    ...payload([]), entry_id: replies[4].session_leaf_id,
  });
  await client.request("continue-original", "run_turn", {
    ...payload([userMessage("user-6")]),
    session_branch: { entry_id: replies[4].session_leaf_id },
  });
  assert.ok(transcript().some(([role, text]) => role === "assistant" && text === "answer-5"));
  assert.ok(!transcript().some(([, text]) => text === "answer-6"));
  await client.request("retry-first-branch", "navigate_session", { ...payload([]), reset: true });
  await client.request("retry-first", "run_turn", {
    ...payload([userMessage("user-1")]), host_tools: [hostTool("different_tool")],
    session_branch: {},
  });
  assert.deepEqual(transcript(), [["user", "user-1"]]);
  await client.request("edit-first-branch", "navigate_session", { ...payload([]), reset: true });
  await client.request("edit-first", "run_turn", {
    ...payload([userMessage("edited first")]), session_branch: {},
  });
  assert.deepEqual(transcript(), [["user", "edited first"]]);

  // Edit a middle turn after a real process restart and model/tool changes.
  await client.close();
  const restarted = new BridgeClient();
  await restarted.request("edit-second", "run_turn", {
    ...payload([userMessage("edited second")]),
    model_config: { ...config, model_id: "changed-model" },
    host_tools: [hostTool("different_tool")],
    session_branch: { entry_id: replies[0].session_leaf_id },
  });
  assert.deepEqual(transcript(), [
    ["user", "user-1"], ["assistant", "answer-1"], ["user", "edited second"],
  ]);

  // Missing refs must retain the visible prefix without restoring the old tail.
  await restarted.request("legacy-edit-second", "run_turn", {
    ...payload([
      userMessage("user-1"),
      { role: "assistant", content: [{ type: "text", text: "answer-1" }] },
      userMessage("legacy edited second"),
    ]),
    session_branch: {},
  });
  assert.deepEqual(transcript(), [
    ["user", "user-1"], ["assistant", "answer-1"], ["user", "legacy edited second"],
  ]);

  const requestCount = requests.length;
  await assert.rejects(restarted.request("invalid-branch", "run_turn", {
    ...payload([userMessage("must never be sent")]),
    session_branch: { entry_id: "missing-entry" },
  }), /not found/);
  assert.equal(requests.length, requestCount);
});

test("imports validated Pi JSONL into a relocated session file", async (t) => {
  const home = await mkdtemp(join(tmpdir(), "aether-jsonl-import-"));
  t.after(() => rm(home, { recursive: true, force: true }));
  const client = new BridgeClient({ HOME: home, USERPROFILE: home });
  await client.request("jsonl-create", "run_turn", turnPayload("session-jsonl", [userMessage("hello")]));
  const exported = await client.request("jsonl-export", "export_session_jsonl", {
    session_id: "session-jsonl",
  });
  const jsonl = await readFile(exported.exported_path, "utf8");
  await client.request("jsonl-close", "close_session", {
    session_id: "session-jsonl",
    session_file: exported.exported_path,
    delete_file: true,
  });
  const imported = await client.request("jsonl-import", "import_session_jsonl", {
    session_id: "session-jsonl",
    jsonl,
  });
  assert.equal(imported.imported, true);
  assert.match(imported.session_file, /_session-jsonl\.jsonl$/);
  await assert.rejects(
    client.request("jsonl-invalid", "import_session_jsonl", {
      session_id: "other-session",
      jsonl,
    }),
    /header\/session id mismatch/,
  );
});

test("uses Pi Coding Agent native tool schemas and platform runtime sets", async (t) => {
  const home = await mkdtemp(join(tmpdir(), "aether-native-tools-"));
  const workspace = join(home, "alpine-workspace");
  const termuxWorkspace = join(home, "termux-workspace");
  await Promise.all([mkdir(workspace), mkdir(termuxWorkspace)]);
  t.after(() => rm(home, { recursive: true, force: true }));
  const client = new BridgeClient({ HOME: home, USERPROFILE: home });

  const cases = [
    ["android-alpine", "android", "alpine", ["read", "bash", "edit", "write", "grep", "find", "ls"]],
    ["android-termux", "android", "termux", ["read", "bash", "edit", "write"]],
    ["ios-alpine", "ios", "alpine", ["read", "bash", "edit", "write", "grep", "find", "ls"]],
  ];
  for (const [sessionId, platform, runtime, expectedTools] of cases) {
    await client.request(`${sessionId}-turn`, "run_turn", {
      ...turnPayload(sessionId, [userMessage("hello")]),
      platform,
      runtime,
      workspace_directory: workspace,
      termux_workspace_directory: termuxWorkspace,
    });
    const state = await client.request(`${sessionId}-state`, "get_session_state", {
      session_id: sessionId,
    });
    assert.deepEqual(state.active_tools, expectedTools);
  }

  const state = await client.request("android-alpine-schemas", "get_session_state", {
    session_id: "android-alpine",
  });
  const actualByName = Object.fromEntries(state.tools.map((tool) => [tool.name, tool.parameters]));
  const expectedDefinitions = [
    createReadToolDefinition(workspace),
    createBashToolDefinition(workspace),
    createEditToolDefinition(workspace),
    createWriteToolDefinition(workspace),
    createGrepToolDefinition(workspace),
    createFindToolDefinition(workspace),
    createLsToolDefinition(workspace),
  ];
  for (const definition of expectedDefinitions) {
    assert.deepEqual(actualByName[definition.name], definition.parameters);
  }
  assert.equal(actualByName.read.properties.offset.description.includes("1-indexed"), true);
  assert.equal("working_directory" in actualByName.bash.properties, false);
  assert.equal("environment" in actualByName.bash.properties, false);
});

test("allows only Aether-owned host tools and exposes the platform browser", async (t) => {
  const home = await mkdtemp(join(tmpdir(), "aether-host-tools-"));
  t.after(() => rm(home, { recursive: true, force: true }));
  const client = new BridgeClient({ HOME: home, USERPROFILE: home });
  const sharedNames = [
    "aether_config_get",
    "aether_config_set",
    "aether_skill_manage",
    "aether_extension_manage",
    "aether_developer_manage",
  ];
  const removedNames = [
    "analyze_image",
    "activate_skill",
    "read_skill_resource",
    "fetch_web_url",
    "tavily_search",
    "mcp_call_tool",
    "aether_mcp_manage",
  ];
  const requested = ["browser", ...sharedNames, ...removedNames].map((name) => hostTool(name));

  await client.request("android-host-turn", "run_turn", {
    ...turnPayload("android-host", [userMessage("hello")], fauxConfig(), requested),
    platform: "android",
    chrome_enabled: true,
  });
  const android = await client.request("android-host-state", "get_session_state", {
    session_id: "android-host",
  });
  assert.equal(android.active_tools.includes("browser"), true);
  assert.equal(android.active_tools.includes("chrome"), false);
  assert.deepEqual(sharedNames.filter((name) => android.active_tools.includes(name)), sharedNames);
  assert.deepEqual(removedNames.filter((name) => android.active_tools.includes(name)), []);

  await client.request("ios-host-turn", "run_turn", {
    ...turnPayload("ios-host", [userMessage("hello")], fauxConfig(), requested),
    platform: "ios",
    chrome_enabled: true,
  });
  const ios = await client.request("ios-host-state", "get_session_state", {
    session_id: "ios-host",
  });
  assert.equal(ios.active_tools.includes("browser"), true);
  assert.equal(ios.active_tools.includes("chrome"), false);
  assert.deepEqual(sharedNames.filter((name) => ios.active_tools.includes(name)), sharedNames);
  assert.deepEqual(removedNames.filter((name) => ios.active_tools.includes(name)), []);
});

test("accepts steer and follow-up messages on a live persistent harness", async () => {
  const client = new BridgeClient();
  const config = fauxConfig({
    faux_response: "working response with enough tokens to keep the stream active briefly",
    faux_tokens_per_second: 12,
  });
  const run = client.request(
    "steer-turn",
    "run_turn",
    turnPayload("session-steer", [userMessage("start")], config),
    15_000,
  );

  let steer;
  for (let attempt = 0; attempt < 30; attempt += 1) {
    steer = await client.request(`steer-${attempt}`, "steer", {
      session_id: "session-steer",
      message: userMessage("include this too"),
    });
    if (steer.accepted) break;
    await new Promise((resolve) => setTimeout(resolve, 20));
  }
  assert.equal(steer?.accepted, true);
  const steeredResult = await run;
  assert.equal(steeredResult.assistant_text.includes("working response"), true);

  const followUp = await client.request(
    "follow-up",
    "follow_up",
    {
      session_id: "session-steer",
      message: userMessage("one more question"),
    },
    15_000,
  );
  assert.equal(followUp.assistant_text.includes("working response"), true);
  // A deferred injected message continues the same turn, so the follow-up totals
  // must still include the usage reported by the preceding run_turn.
  assert.ok(
    followUp.usage.request_count > steeredResult.usage.request_count,
    JSON.stringify(followUp.usage),
  );
  assert.ok(followUp.usage.total_tokens > steeredResult.usage.total_tokens);
});

test("aborts an active harness by session id", async () => {
  const client = new BridgeClient();
  const config = fauxConfig({
    faux_response: Array.from({ length: 80 }, () => "slow").join(" "),
    faux_tokens_per_second: 1,
  });
  const run = client.request(
    "abort-turn",
    "run_turn",
    turnPayload("session-abort", [userMessage("start slowly")], config),
    15_000,
  );

  let abortResult;
  for (let attempt = 0; attempt < 30; attempt += 1) {
    abortResult = await client.request(`abort-${attempt}`, "abort", {
      session_id: "session-abort",
    });
    if (abortResult.aborted) break;
    await new Promise((resolve) => setTimeout(resolve, 20));
  }
  assert.equal(abortResult?.aborted, true);
  void run.catch(() => {});
});

test("reconnects a failed provider stream without restarting the harness turn", async (t) => {
  let requestCount = 0;
  const server = createServer((request, response) => {
    request.resume();
    request.on("end", () => {
      requestCount += 1;
      response.writeHead(200, { "content-type": "text/event-stream" });
      const content = requestCount === 1 ? "STALE" : "RECOVERED";
      response.write(
        `data: ${JSON.stringify({
          id: `chatcmpl-retry-${requestCount}`,
          object: "chat.completion.chunk",
          created: 1,
          model: "retry-model",
          choices: [
            {
              index: 0,
              delta: { role: "assistant", content },
              finish_reason: null,
            },
          ],
        })}\n\n`,
      );
      if (requestCount === 1) {
        response.end();
        return;
      }
      response.write(
        `data: ${JSON.stringify({
          id: `chatcmpl-retry-${requestCount}`,
          object: "chat.completion.chunk",
          created: 1,
          model: "retry-model",
          choices: [{ index: 0, delta: {}, finish_reason: "stop" }],
        })}\n\n`,
      );
      response.end("data: [DONE]\n\n");
    });
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const address = server.address();
  assert.ok(address && typeof address === "object");

  const client = new BridgeClient();
  const result = await client.request(
    "provider-reconnect",
    "run_turn",
    turnPayload(
      "session-provider-reconnect",
      [userMessage("retry this request")],
      {
        provider_type: "openai_compatible",
        provider_config_id: "provider-reconnect",
        pi_provider_id: "aether-retry-test",
        pi_api: "openai-completions",
        model_id: "retry-model",
        base_url: `http://127.0.0.1:${address.port}/v1`,
        api_key: "secret-key",
        reasoning: false,
        max_retries: 2,
        max_retry_delay_ms: 1,
      },
    ),
  );

  assert.equal(requestCount, 2);
  assert.equal(result.assistant_text, "RECOVERED", JSON.stringify(result));
  assert.deepEqual(
    client.events
      .filter(
        (frame) =>
          frame.id === "provider-reconnect" &&
          ["assistant_text_delta", "assistant_stream_reset", "assistant_retry"].includes(
            frame.event,
          ),
      )
      .map((frame) => frame.event),
    ["assistant_text_delta", "assistant_stream_reset", "assistant_retry", "assistant_text_delta"],
  );
});

test("reports Pi AgentSession retry errors", async () => {
  const unavailable = createServer();
  await new Promise((resolve) => unavailable.listen(0, "127.0.0.1", resolve));
  const address = unavailable.address();
  assert.ok(address && typeof address === "object");
  await new Promise((resolve) => unavailable.close(resolve));

  const client = new BridgeClient();
  const run = client.request(
    "provider-network-detail",
    "run_turn",
    turnPayload(
      "session-provider-network-detail",
      [userMessage("show the network failure")],
      {
        provider_type: "openai_compatible",
        provider_config_id: "provider-network-detail",
        pi_provider_id: "aether-network-detail-test",
        pi_api: "openai-completions",
        model_id: "network-detail-model",
        base_url: `http://127.0.0.1:${address.port}/v1`,
        api_key: "secret-key",
        reasoning: false,
        max_retries: 1,
        max_retry_delay_ms: 1,
      },
    ),
  );
  const retry = await client.waitForEvent(
    (frame) => frame.id === "provider-network-detail" && frame.event === "assistant_retry",
  );
  await run;

  assert.equal(typeof retry.payload.error_message, "string");
  assert.notEqual(retry.payload.error_message.trim(), "");
});

test("maps a custom OpenAI-compatible provider through Pi", async (t) => {
  let receivedRequest;
  const server = createServer((request, response) => {
    const chunks = [];
    request.on("data", (chunk) => chunks.push(chunk));
    request.on("end", () => {
      receivedRequest = {
        url: request.url,
        authorization: request.headers.authorization,
        customHeader: request.headers["x-aether-test"],
        body: JSON.parse(Buffer.concat(chunks).toString("utf8")),
      };
      response.writeHead(200, { "content-type": "text/event-stream" });
      response.write(
        `data: ${JSON.stringify({
          id: "chatcmpl-pi-test",
          object: "chat.completion.chunk",
          created: 1,
          model: "custom-model",
          choices: [
            {
              index: 0,
              delta: { role: "assistant", content: "CUSTOM_OK" },
              finish_reason: null,
            },
          ],
        })}\n\n`,
      );
      response.write(
        `data: ${JSON.stringify({
          id: "chatcmpl-pi-test",
          object: "chat.completion.chunk",
          created: 1,
          model: "custom-model",
          choices: [{ index: 0, delta: {}, finish_reason: "stop" }],
          usage: {
            prompt_tokens: 4,
            completion_tokens: 2,
            total_tokens: 6,
          },
        })}\n\n`,
      );
      response.end("data: [DONE]\n\n");
    });
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const address = server.address();
  assert.ok(address && typeof address === "object");

  const client = new BridgeClient();
  const result = await client.request(
    "custom-completion",
    "complete_once",
    {
      model_config: {
        provider_type: "openai_compatible",
        provider_config_id: "custom-completion",
        pi_provider_id: "aether-test",
        pi_api: "openai-completions",
        model_id: "custom-model",
        base_url: `http://127.0.0.1:${address.port}/v1`,
        api_key: "secret-key",
        custom_headers: { "X-Aether-Test": "present" },
        reasoning: false,
      },
      system_prompt: "Reply briefly.",
      messages: [userMessage("hello")],
      stream: false,
    },
  );

  assert.equal(result.assistant_text, "CUSTOM_OK", JSON.stringify(result));
  assert.equal(receivedRequest.url, "/v1/chat/completions");
  assert.equal(receivedRequest.authorization, "Bearer secret-key");
  assert.equal(receivedRequest.customHeader, "present");
  assert.equal(receivedRequest.body.model, "custom-model");
});

test("falls back from developer to system only for a structured role rejection", async (t) => {
  const receivedRoles = [];
  const server = createServer((request, response) => {
    const chunks = [];
    request.on("data", (chunk) => chunks.push(chunk));
    request.on("end", () => {
      const body = JSON.parse(Buffer.concat(chunks).toString("utf8"));
      const role = body.messages?.[0]?.role;
      receivedRoles.push(role);
      if (role === "developer") {
        response.writeHead(400, { "content-type": "application/json" });
        response.end(JSON.stringify({
          detail: [{
            type: "literal_error",
            loc: ["body", "messages", 0, "role"],
            msg: "Input should be 'system', 'user', 'assistant' or 'tool'",
            input: "developer",
          }],
        }));
        return;
      }
      writeSuccessfulChatCompletion(response, "FALLBACK_OK", "fallback-model");
    });
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const address = server.address();
  assert.ok(address && typeof address === "object");

  const client = new BridgeClient();
  const result = await client.request("developer-fallback", "complete_once", {
    model_config: {
      provider_type: "openai_compatible",
      provider_config_id: "developer-fallback",
      pi_provider_id: "aether-developer-fallback",
      pi_api: "openai-completions",
      model_id: "fallback-model",
      base_url: `http://127.0.0.1:${address.port}/v1`,
      api_key: "secret-key",
      reasoning: true,
      max_retries: 0,
    },
    system_prompt: "Reply briefly.",
    messages: [userMessage("hello")],
    reasoning: "low",
  });

  assert.equal(result.assistant_text, "FALLBACK_OK", JSON.stringify(result));
  assert.equal(result.developer_role_unsupported_detected, true);
  assert.deepEqual(receivedRoles, ["developer", "system"]);
});

test("recognizes explicit developer-role rejections across provider error formats", async (t) => {
  const cases = [
    {
      model: "unsupported-value-model",
      error: {
        error: {
          message: "Unsupported value 'developer' for messages[0].role.",
          code: "unsupported_value",
          param: "messages[0].role",
        },
      },
    },
    {
      model: "developer-message-model",
      error: { message: "Developer messages are not supported by this endpoint." },
    },
    {
      model: "role-path-model",
      error: { detail: "messages[0].role does not support 'developer'." },
    },
  ];
  const rolesByModel = new Map(cases.map(({ model }) => [model, []]));
  const errorsByModel = new Map(cases.map(({ model, error }) => [model, error]));
  const server = createServer((request, response) => {
    const chunks = [];
    request.on("data", (chunk) => chunks.push(chunk));
    request.on("end", () => {
      const body = JSON.parse(Buffer.concat(chunks).toString("utf8"));
      const role = body.messages?.[0]?.role;
      rolesByModel.get(body.model)?.push(role);
      if (role === "developer") {
        response.writeHead(400, { "content-type": "application/json" });
        response.end(JSON.stringify(errorsByModel.get(body.model)));
        return;
      }
      writeSuccessfulChatCompletion(response, "FALLBACK_OK", body.model);
    });
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const address = server.address();
  assert.ok(address && typeof address === "object");

  const client = new BridgeClient();
  for (const { model } of cases) {
    const result = await client.request(`developer-fallback-${model}`, "complete_once", {
      model_config: {
        provider_type: "openai_compatible",
        provider_config_id: `developer-fallback-${model}`,
        pi_provider_id: "aether-developer-fallback",
        pi_api: "openai-completions",
        model_id: model,
        base_url: `http://127.0.0.1:${address.port}/v1`,
        api_key: "secret-key",
        reasoning: true,
        max_retries: 0,
      },
      system_prompt: "Reply briefly.",
      messages: [userMessage("hello")],
      reasoning: "low",
    });

    assert.equal(result.assistant_text, "FALLBACK_OK", JSON.stringify(result));
    assert.equal(result.developer_role_unsupported_detected, true);
    assert.deepEqual(rolesByModel.get(model), ["developer", "system"]);
  }
});

test("applies the developer-role fallback inside an agent turn", async (t) => {
  const receivedRoles = [];
  const server = createServer((request, response) => {
    const chunks = [];
    request.on("data", (chunk) => chunks.push(chunk));
    request.on("end", () => {
      const body = JSON.parse(Buffer.concat(chunks).toString("utf8"));
      const role = body.messages?.[0]?.role;
      receivedRoles.push(role);
      if (role === "developer") {
        response.writeHead(400, { "content-type": "application/json" });
        response.end(JSON.stringify({
          error: {
            message: "Invalid value: 'developer'. Supported values are: 'system', 'user', 'assistant', and 'tool'.",
            type: "invalid_request_error",
            param: "messages[0].role",
          },
        }));
        return;
      }
      writeSuccessfulChatCompletion(response, "AGENT_FALLBACK_OK", "agent-fallback-model");
    });
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const address = server.address();
  assert.ok(address && typeof address === "object");

  const client = new BridgeClient();
  const result = await client.request(
    "developer-agent-fallback",
    "run_turn",
    {
      ...turnPayload("session-developer-agent-fallback", [userMessage("hello")], {
        provider_type: "openai_compatible",
        provider_config_id: "developer-agent-fallback",
        pi_provider_id: "aether-developer-agent-fallback",
        pi_api: "openai-completions",
        model_id: "agent-fallback-model",
        base_url: `http://127.0.0.1:${address.port}/v1`,
        api_key: "secret-key",
        reasoning: true,
        max_retries: 0,
      }),
      reasoning: "low",
    },
  );

  assert.equal(result.assistant_text, "AGENT_FALLBACK_OK", JSON.stringify(result));
  assert.equal(result.developer_role_unsupported_detected, true);
  assert.deepEqual(receivedRoles, ["developer", "system"]);
});

test("does not treat unrelated developer errors as role incompatibility", async (t) => {
  let requestCount = 0;
  const server = createServer((request, response) => {
    request.resume();
    request.on("end", () => {
      requestCount += 1;
      response.writeHead(401, { "content-type": "application/json" });
      response.end(JSON.stringify({
        error: { message: "The developer account API key is invalid." },
      }));
    });
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const address = server.address();
  assert.ok(address && typeof address === "object");

  const client = new BridgeClient();
  const result = await client.request("developer-unrelated-error", "complete_once", {
    model_config: {
      provider_type: "openai_compatible",
      provider_config_id: "developer-unrelated-error",
      pi_provider_id: "aether-developer-unrelated-error",
      pi_api: "openai-completions",
      model_id: "unrelated-error-model",
      base_url: `http://127.0.0.1:${address.port}/v1`,
      api_key: "secret-key",
      reasoning: true,
      max_retries: 0,
    },
    system_prompt: "Reply briefly.",
    messages: [userMessage("hello")],
    reasoning: "low",
  });

  assert.match(result.error_message, /developer account api key is invalid/i);
  assert.equal(result.developer_role_unsupported_detected, false);
  assert.equal(requestCount, 1);
});

test("uses system immediately when the provider is already marked", async (t) => {
  let receivedRole;
  const server = createServer((request, response) => {
    const chunks = [];
    request.on("data", (chunk) => chunks.push(chunk));
    request.on("end", () => {
      const body = JSON.parse(Buffer.concat(chunks).toString("utf8"));
      receivedRole = body.messages?.[0]?.role;
      writeSuccessfulChatCompletion(response, "MARKED_OK", "marked-model");
    });
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const address = server.address();
  assert.ok(address && typeof address === "object");

  const client = new BridgeClient();
  const result = await client.request("developer-marked", "complete_once", {
    model_config: {
      provider_type: "openai_compatible",
      provider_config_id: "developer-marked",
      pi_provider_id: "aether-developer-marked",
      pi_api: "openai-completions",
      model_id: "marked-model",
      base_url: `http://127.0.0.1:${address.port}/v1`,
      api_key: "secret-key",
      reasoning: true,
      supports_developer_role: false,
      max_retries: 0,
    },
    system_prompt: "Reply briefly.",
    messages: [userMessage("hello")],
    reasoning: "low",
  });

  assert.equal(result.assistant_text, "MARKED_OK", JSON.stringify(result));
  assert.equal(result.developer_role_unsupported_detected, false);
  assert.equal(receivedRole, "system");
});

test("service tier reaches Chat Completions bodies and is omitted when blank", async (t) => {
  const bodies = [];
  const server = createServer((request, response) => {
    const chunks = [];
    request.on("data", chunk => chunks.push(chunk));
    request.on("end", () => {
      bodies.push(JSON.parse(Buffer.concat(chunks).toString("utf8")));
      writeSuccessfulChatCompletion(response, "TIER_OK", "tier-model");
    });
  });
  await new Promise(resolve => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise(resolve => server.close(resolve)));
  const client = new BridgeClient();
  for (const tier of [undefined, "  ", " fast ", "ultrafast", "priority"]) {
    const result = await client.request(`tier-${tier}`, "complete_once", {
      model_config: {
        provider_type: "openai_compatible", provider_config_id: "tier-test",
        pi_provider_id: "aether-tier", pi_api: "openai-completions",
        model_id: "tier-model", base_url: `http://127.0.0.1:${server.address().port}/v1`,
        api_key: "test", service_tier: tier, compatibility_mode: true, max_retries: 0,
      },
      messages: [userMessage("hello")],
    });
    assert.equal(result.assistant_text, "TIER_OK", JSON.stringify(result));
    assert.equal(bodies.at(-1).service_tier, tier?.trim() || undefined);
    if (!tier?.trim()) assert.equal(Object.hasOwn(bodies.at(-1), "service_tier"), false);
  }
  const sessionDirectory = await mkdtemp(join(tmpdir(), "aether-service-tier-"));
  t.after(() => rm(sessionDirectory, { recursive: true, force: true }));
  await client.request("tier-agent", "run_turn", {
    ...turnPayload("tier-session", [userMessage("hello")], {
      provider_type: "openai_compatible", provider_config_id: "tier-test",
      pi_provider_id: "aether-tier", pi_api: "openai-completions",
      model_id: "tier-model", base_url: `http://127.0.0.1:${server.address().port}/v1`,
      api_key: "test", service_tier: "ultrafast", max_retries: 0,
    }),
    workspace_directory: sessionDirectory,
    session_directory: sessionDirectory,
  });
  assert.equal(bodies.at(-1).service_tier, "ultrafast");
});

test("compatibility mode sends system and developer instructions as user messages", async (t) => {
  let receivedRoles = [];
  const server = createServer((request, response) => {
    const chunks = [];
    request.on("data", (chunk) => chunks.push(chunk));
    request.on("end", () => {
      const body = JSON.parse(Buffer.concat(chunks).toString("utf8"));
      receivedRoles = body.messages?.map((message) => message.role) ?? [];
      writeSuccessfulChatCompletion(response, "COMPATIBLE_OK", "compatible-model");
    });
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const address = server.address();
  assert.ok(address && typeof address === "object");

  const client = new BridgeClient();
  const result = await client.request("compatibility-mode", "complete_once", {
    model_config: {
      provider_type: "openai_compatible",
      provider_config_id: "compatibility-mode",
      pi_provider_id: "aether-compatibility-mode",
      pi_api: "openai-completions",
      model_id: "compatible-model",
      base_url: `http://127.0.0.1:${address.port}/v1`,
      api_key: "secret-key",
      compatibility_mode: true,
      reasoning: true,
      max_retries: 0,
    },
    system_prompt: "Reply briefly.",
    messages: [userMessage("hello")],
    reasoning: "low",
  });

  assert.equal(result.assistant_text, "COMPATIBLE_OK", JSON.stringify(result));
  assert.ok(receivedRoles.length >= 2, JSON.stringify(receivedRoles));
  assert.ok(receivedRoles.every((role) => role !== "system" && role !== "developer"));
  assert.equal(receivedRoles[0], "user");
});

test("passes reasoning_effort none when off is selected for a model with thinkingLevelMap off: none", async (t) => {
  let receivedRequest;
  const server = createServer((request, response) => {
    const chunks = [];
    request.on("data", (chunk) => chunks.push(chunk));
    request.on("end", () => {
      receivedRequest = {
        url: request.url,
        authorization: request.headers.authorization,
        body: JSON.parse(Buffer.concat(chunks).toString("utf8")),
      };
      response.writeHead(200, { "content-type": "text/event-stream" });
      response.write(
        `data: ${JSON.stringify({
          id: "chatcmpl-pi-none-test",
          object: "chat.completion.chunk",
          created: 1,
          model: "reasoning-model",
          choices: [
            {
              index: 0,
              delta: { role: "assistant", content: "NONE_OK" },
              finish_reason: null,
            },
          ],
        })}\n\n`,
      );
      response.write(
        `data: ${JSON.stringify({
          id: "chatcmpl-pi-none-test",
          object: "chat.completion.chunk",
          created: 1,
          model: "reasoning-model",
          choices: [{ index: 0, delta: {}, finish_reason: "stop" }],
          usage: {
            prompt_tokens: 4,
            completion_tokens: 2,
            total_tokens: 6,
          },
        })}\n\n`,
      );
      response.end("data: [DONE]\n\n");
    });
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const address = server.address();
  assert.ok(address && typeof address === "object");

  const client = new BridgeClient();
  const result = await client.request(
    "custom-reasoning-none",
    "complete_once",
    {
      model_config: {
        provider_type: "openai_compatible",
        provider_config_id: "custom-reasoning-none",
        pi_provider_id: "aether-test-reasoning",
        pi_api: "openai-completions",
        model_id: "reasoning-model",
        base_url: `http://127.0.0.1:${address.port}/v1`,
        api_key: "secret-key",
        reasoning: true,
        thinking_level_map: { off: "none" },
      },
      reasoning: "off",
      system_prompt: "Reply briefly.",
      messages: [userMessage("hello")],
      stream: false,
    },
  );

  assert.equal(result.assistant_text, "NONE_OK", JSON.stringify(result));
  assert.equal(receivedRequest.body.reasoning_effort, "none");
  assert.equal(Object.hasOwn(result.usage, "reasoning_tokens"), false);
});

test("uses models.dev thinking levels instead of Pi's bundled catalog", async (t) => {
  const receivedBodies = [];
  const server = createServer((request, response) => {
    const chunks = [];
    request.on("data", (chunk) => chunks.push(chunk));
    request.on("end", () => {
      receivedBodies.push(JSON.parse(Buffer.concat(chunks).toString("utf8")));
      response.writeHead(200, { "content-type": "text/event-stream" });
      response.write(
        `data: ${JSON.stringify({
          id: "chatcmpl-models-dev",
          object: "chat.completion.chunk",
          created: 1,
          model: "muse-spark-1.3",
          choices: [{ index: 0, delta: { role: "assistant", content: "OK" }, finish_reason: "stop" }],
        })}\n\n`,
      );
      response.end("data: [DONE]\n\n");
    });
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const address = server.address();
  assert.ok(address && typeof address === "object");

  const client = new BridgeClient();
  const complete = (id, reasoning, thinkingLevels) =>
    client.request(id, "complete_once", {
      model_config: {
        provider_type: "custom",
        provider_config_id: id,
        pi_provider_id: `aether-${id}`,
        pi_api: "openai-completions",
        model_id: "muse-spark-1.3",
        base_url: `http://127.0.0.1:${address.port}/v1`,
        api_key: "secret-key",
        reasoning: true,
        models_dev: { reasoning: true, thinking_levels: thinkingLevels },
      },
      reasoning,
      system_prompt: "Reply briefly.",
      messages: [userMessage("hello")],
      stream: false,
    });

  await complete("models-dev-max", "max", ["minimal", "low", "medium", "high", "xhigh", "max"]);
  await complete("models-dev-no-max", "max", ["minimal", "low", "medium", "high", "xhigh"]);
  await complete("models-dev-no-minimal", "minimal", ["low", "medium", "high"]);

  assert.deepEqual(
    receivedBodies.map((body) => body.reasoning_effort),
    ["max", "xhigh", "low"],
  );
});

test("models.dev thinking levels override Pi's bundled catalog for built-in providers", async (t) => {
  const receivedBodies = [];
  const server = createServer((request, response) => {
    const chunks = [];
    request.on("data", (chunk) => chunks.push(chunk));
    request.on("end", () => {
      receivedBodies.push(JSON.parse(Buffer.concat(chunks).toString("utf8")));
      response.writeHead(400, { "content-type": "application/json" });
      response.end(JSON.stringify({ error: { message: "expected test failure" } }));
    });
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const address = server.address();
  assert.ok(address && typeof address === "object");

  const client = new BridgeClient();
  const complete = (providerId, modelId, thinkingLevels) =>
    client.request(`builtin-models-dev-${providerId}`, "complete_once", {
      model_config: {
        provider_type: "builtin",
        provider_config_id: `builtin-models-dev-${providerId}`,
        pi_provider_id: providerId,
        pi_api: "builtin",
        model_id: modelId,
        base_url: `http://127.0.0.1:${address.port}/v1`,
        api_key: "secret-key",
        reasoning: true,
        max_retries: 0,
        models_dev: { reasoning: true, thinking_levels: thinkingLevels },
      },
      system_prompt: "Reply briefly.",
      messages: [userMessage("hello")],
      reasoning: "max",
      stream: false,
    });

  // Pi's bundled OpenCode entry maps max to null; models.dev says it is supported.
  await complete("opencode", "muse-spark-1.3", ["minimal", "low", "medium", "high", "xhigh", "max"]);
  // Pi's bundled OpenRouter entry supports max; models.dev says it is not.
  await complete("openrouter", "meta/muse-spark-1.3", ["minimal", "low", "medium", "high", "xhigh"]);

  assert.deepEqual(
    receivedBodies.map((body) => body.reasoning?.effort ?? body.reasoning_effort),
    ["max", "xhigh"],
  );
});

test("updates reasoning effort when reusing an agent session", async (t) => {
  const receivedBodies = [];
  const server = createServer((request, response) => {
    const chunks = [];
    request.on("data", (chunk) => chunks.push(chunk));
    request.on("end", () => {
      const body = JSON.parse(Buffer.concat(chunks).toString("utf8"));
      receivedBodies.push(body);
      const answer = body.reasoning_effort === "none" ? "NONE_OK" : "LOW_OK";
      response.writeHead(200, { "content-type": "text/event-stream" });
      response.write(
        `data: ${JSON.stringify({
          id: `chatcmpl-agent-reasoning-${receivedBodies.length}`,
          object: "chat.completion.chunk",
          created: 1,
          model: "reasoning-model",
          choices: [{
            index: 0,
            delta: { role: "assistant", reasoning_content: "HIDDEN_REASONING" },
            finish_reason: null,
          }],
        })}\n\n`,
      );
      response.write(
        `data: ${JSON.stringify({
          id: `chatcmpl-agent-reasoning-${receivedBodies.length}`,
          object: "chat.completion.chunk",
          created: 1,
          model: "reasoning-model",
          choices: [{ index: 0, delta: { content: answer }, finish_reason: null }],
        })}\n\n`,
      );
      response.write(
        `data: ${JSON.stringify({
          id: `chatcmpl-agent-reasoning-${receivedBodies.length}`,
          object: "chat.completion.chunk",
          created: 1,
          model: "reasoning-model",
          choices: [{ index: 0, delta: {}, finish_reason: "stop" }],
          usage: { prompt_tokens: 4, completion_tokens: 4, total_tokens: 8 },
        })}\n\n`,
      );
      response.end("data: [DONE]\n\n");
    });
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const address = server.address();
  assert.ok(address && typeof address === "object");

  const client = new BridgeClient();
  const config = {
    provider_type: "openai_compatible",
    provider_config_id: "agent-reasoning-level",
    pi_provider_id: "aether-test-agent-reasoning",
    pi_api: "openai-completions",
    model_id: "reasoning-model",
    base_url: `http://127.0.0.1:${address.port}/v1`,
    api_key: "secret-key",
    reasoning: true,
    thinking_level_map: { off: "none" },
  };
  const sessionId = "session-agent-reasoning-level";
  const low = await client.request(
    "agent-reasoning-low",
    "run_turn",
    { ...turnPayload(sessionId, [userMessage("first")], config), reasoning: "low" },
  );
  const off = await client.request(
    "agent-reasoning-off",
    "run_turn",
    { ...turnPayload(sessionId, [userMessage("second")], config), reasoning: "off" },
  );

  assert.equal(low.session_reused, false);
  assert.equal(off.session_reused, true);
  assert.deepEqual(receivedBodies.map((body) => body.reasoning_effort), ["low", "none"]);
  assert.equal(off.reasoning_text, "HIDDEN_REASONING");
  assert.equal(off.assistant_text, "NONE_OK");
  assert.ok(
    client.events.some(
      (frame) =>
        frame.id === "agent-reasoning-off" &&
        frame.event === "assistant_reasoning_delta" &&
        frame.payload.delta === "HIDDEN_REASONING",
    ),
  );
});

test("reads top-level reasoning_tokens from OpenAI-compatible completion usage", async (t) => {
  const server = createServer((request, response) => {
    request.resume();
    request.on("end", () => {
      response.writeHead(200, { "content-type": "text/event-stream" });
      response.write(
        `data: ${JSON.stringify({
          id: "chatcmpl-top-level-reasoning-usage",
          object: "chat.completion.chunk",
          created: 1,
          model: "reasoning-model",
          choices: [
            {
              index: 0,
              delta: { role: "assistant", reasoning_content: "Brief reasoning" },
              finish_reason: null,
            },
          ],
        })}\n\n`,
      );
      response.write(
        `data: ${JSON.stringify({
          id: "chatcmpl-top-level-reasoning-usage",
          object: "chat.completion.chunk",
          created: 1,
          model: "reasoning-model",
          choices: [
            {
              index: 0,
              delta: { content: "ANSWER" },
              finish_reason: null,
            },
          ],
        })}\n\n`,
      );
      response.write(
        `data: ${JSON.stringify({
          id: "chatcmpl-top-level-reasoning-usage",
          object: "chat.completion.chunk",
          created: 1,
          model: "reasoning-model",
          choices: [{ index: 0, delta: {}, finish_reason: "stop" }],
          usage: {
            prompt_tokens: 4,
            completion_tokens: 9,
            total_tokens: 13,
            reasoning_tokens: 5,
          },
        })}\n\n`,
      );
      response.end("data: [DONE]\n\n");
    });
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const address = server.address();
  assert.ok(address && typeof address === "object");

  const client = new BridgeClient();
  const result = await client.request(
    "custom-top-level-reasoning-usage",
    "complete_once",
    {
      model_config: {
        provider_type: "openai_compatible",
        provider_config_id: "custom-top-level-reasoning-usage",
        pi_provider_id: "aether-test-reasoning",
        pi_api: "openai-completions",
        model_id: "reasoning-model",
        base_url: `http://127.0.0.1:${address.port}/v1`,
        api_key: "secret-key",
        reasoning: true,
      },
      reasoning: "low",
      system_prompt: "Reply briefly.",
      messages: [userMessage("hello")],
      stream: false,
    },
  );

  assert.equal(result.assistant_text, "ANSWER", JSON.stringify(result));
  assert.equal(result.reasoning_text, "Brief reasoning", JSON.stringify(result));
  assert.equal(result.usage.reasoning_tokens, 5, JSON.stringify(result));
});

test("accepts arbitrary manual model IDs for a built-in provider", async (t) => {
  let receivedRequest;
  const server = createServer((request, response) => {
    const chunks = [];
    request.on("data", (chunk) => chunks.push(chunk));
    request.on("end", () => {
      receivedRequest = {
        url: request.url,
        authorization: request.headers.authorization,
        customHeader: request.headers["x-aether-test"],
        body: JSON.parse(Buffer.concat(chunks).toString("utf8")),
      };
      response.writeHead(400, { "content-type": "application/json" });
      response.end(JSON.stringify({ error: { message: "expected test failure" } }));
    });
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const address = server.address();
  assert.ok(address && typeof address === "object");

  const client = new BridgeClient();
  const result = await client.request("custom-openai-native", "complete_once", {
    model_config: {
      provider_type: "builtin",
      provider_config_id: "custom-openai-native",
      service_tier: "ultrafast",
      pi_provider_id: "openai",
      pi_api: "builtin",
      model_id: "sfsefehfjksdnf",
      base_url: `http://127.0.0.1:${address.port}/v1`,
      api_key: "secret-key",
      custom_headers: { "X-Aether-Test": "present" },
      reasoning: true,
      max_retries: 0,
    },
    system_prompt: "Reply briefly.",
    messages: [userMessage("hello")],
    reasoning: "high",
    stream: false,
  });

  assert.match(result.error_message, /expected test failure|400/);
  assert.equal(receivedRequest.url, "/v1/responses");
  assert.equal(receivedRequest.authorization, "Bearer secret-key");
  assert.equal(receivedRequest.customHeader, "present");
  assert.equal(receivedRequest.body.model, "sfsefehfjksdnf");
  assert.equal(receivedRequest.body.reasoning.effort, "high");
  assert.equal(receivedRequest.body.service_tier, "ultrafast");
});

test("routes built-in models on a default base URL to the matching provider endpoint", async (t) => {
  const requestedPaths = [];
  const server = createServer((request, response) => {
    requestedPaths.push(request.url);
    request.resume();
    request.on("end", () => {
      response.writeHead(400, { "content-type": "application/json" });
      response.end(JSON.stringify({ error: { message: "expected test failure" } }));
    });
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const address = server.address();
  assert.ok(address && typeof address === "object");

  const client = new BridgeClient(
    fetchRedirectEnvironment(`http://127.0.0.1:${address.port}`, ["openrouter.ai", "api.fireworks.ai"]),
  );
  t.after(() => client.close());

  const cases = [
    // Not in Pi's catalog yet, as with a model picked from the live model list.
    ["openrouter", "https://openrouter.ai/api/v1", "vendor/unreleased-model", "/api/v1/chat/completions"],
    // Catalog models whose endpoint differs from the provider's default base URL.
    ["openrouter", "https://openrouter.ai/api/v1/", "anthropic/claude-sonnet-5", "/api/v1/messages"],
    [
      "fireworks",
      "https://api.fireworks.ai/inference",
      "accounts/fireworks/models/glm-5p3",
      "/inference/v1/chat/completions",
    ],
  ];
  for (const [index, [providerId, baseUrl, modelId]] of cases.entries()) {
    await client.request(`default-base-url-${index}`, "complete_once", {
      model_config: {
        provider_type: "builtin",
        provider_config_id: `default-base-url-${providerId}`,
        pi_provider_id: providerId,
        pi_api: "builtin",
        model_id: modelId,
        base_url: baseUrl,
        api_key: "secret-key",
        max_retries: 0,
      },
      system_prompt: "Reply briefly.",
      messages: [userMessage("hello")],
      stream: false,
    });
  }

  assert.deepEqual(
    requestedPaths.map((path) => path.split("?")[0]),
    cases.map((testCase) => testCase[3]),
  );
});

test("omits explicit cache mode for custom OpenAI Responses endpoints", async (t) => {
  const home = await mkdtemp(join(tmpdir(), "aether-custom-responses-"));
  const api = await createOpenAIResponsesServer();
  const client = new BridgeClient({ HOME: home, USERPROFILE: home });
  t.after(async () => {
    await client.close();
    await api.close();
    await rm(home, { recursive: true, force: true });
  });

  const sessionId = "custom-responses-compaction";
  await runResponsesTurns(
    client,
    sessionId,
    openAIResponsesModelConfig(api.baseUrl),
    home,
  );
  const compacted = await client.request(
    "custom-responses-compact",
    "compact_session",
    { session_id: sessionId },
    20_000,
  );

  assert.ok(compacted.compaction);
  assert.equal(api.requests.length, RESPONSES_TEST_TURN_COUNT + 1);
  for (const request of api.requests) {
    assert.equal(request.url, "/v1/responses");
    assert.equal(
      Object.prototype.hasOwnProperty.call(request.body, "prompt_cache_options"),
      false,
    );
  }
});

test("preserves explicit cache mode for the official OpenAI Responses endpoint", async (t) => {
  const home = await mkdtemp(join(tmpdir(), "aether-official-responses-"));
  const api = await createOpenAIResponsesServer();
  const client = new BridgeClient({
    HOME: home,
    USERPROFILE: home,
    ...fetchRedirectEnvironment(api.baseUrl, ["api.openai.com"]),
  });
  t.after(async () => {
    await client.close();
    await api.close();
    await rm(home, { recursive: true, force: true });
  });

  const sessionId = "official-responses-compaction";
  await runResponsesTurns(
    client,
    sessionId,
    openAIResponsesModelConfig("https://API.OPENAI.COM:443/v1/", {
      provider_config_id: sessionId,
    }),
    home,
  );
  const compacted = await client.request(
    "official-responses-compact",
    "compact_session",
    { session_id: sessionId },
    20_000,
  );

  assert.ok(compacted.compaction);
  assert.equal(api.requests.length, RESPONSES_TEST_TURN_COUNT + 1);
  for (const request of api.requests) {
    assert.equal(request.url, "/v1/responses");
  }
  for (const request of api.requests.slice(0, -1)) {
    assert.equal(
      Object.prototype.hasOwnProperty.call(request.body, "prompt_cache_options"),
      false,
    );
  }
  assert.deepEqual(api.requests.at(-1).body.prompt_cache_options, { mode: "explicit" });
});

test("lists every built-in Pi provider and its model catalog", async () => {
  const client = new BridgeClient();
  const catalog = await client.request("providers", "list_providers");
  const providers = catalog.providers;

  // 44 bundled Pi providers minus the classifier-only typesafe provider and
  // google-ai-ultra (excluded from builtinProviders; requires an app-specific Google client).
  assert.equal(providers.length, 42);
  assert.equal(new Set(providers.map((provider) => provider.id)).size, providers.length);
  assert.ok(providers.every((provider) => provider.models.length > 0));
  assert.ok(providers.every((provider) => provider.models.every((model) => model.id)));

  const oauthProviders = providers
    .filter((provider) => provider.auth.oauth)
    .map((provider) => provider.id)
    .sort();
  assert.deepEqual(oauthProviders, [
    "anthropic",
    "github-copilot",
    "kimi-coding",
    "meta",
    "openai",
    "openai-codex",
    "openrouter",
    "radius",
    "xai",
  ]);
});

test("validates Pi OAuth protocol requests without legacy provider fallbacks", async () => {
  const client = new BridgeClient();
  const promptResult = await client.request("prompt-missing", "auth_prompt_result", {
    prompt_id: "missing",
    value: "unused",
  });
  assert.equal(promptResult.accepted, false);

  await assert.rejects(
    client.request("oauth-unsupported", "login_provider", {
      provider_id: "deepseek",
      provider_config_id: `test-${"deepseek"}`,
    }),
    /does not support OAuth/,
  );
  await assert.rejects(
    client.request("oauth-unknown", "login_provider", {
      provider_id: "legacy-custom-provider",
      provider_config_id: "test-unknown",
    }),
    /Unknown built-in Pi provider/,
  );
});

test("bundles every Pi OAuth flow into the standalone bridge", async () => {
  const client = new BridgeClient();
  const providers = [
    ["openai-codex", "select"],
    ["github-copilot", "text"],
    ["anthropic", "select"],
  ];

  for (const [providerId, expectedPromptType] of providers) {
    const requestId = `oauth-bundle-${providerId}`;
    const login = client.request(
      requestId,
      "login_provider",
      {
        provider_id: providerId,
        provider_config_id: `test-${providerId}`,
      },
      15_000,
    );
    const prompt = await client.waitForEvent(
      (frame) => frame.id === requestId && frame.event === "auth_prompt",
      10_000,
    );
    assert.equal(prompt.payload.prompt_type, expectedPromptType);

    let pendingPrompt = prompt;
    if (providerId === "anthropic") {
      await client.request("anthropic-copy-code", "auth_prompt_result", {
        prompt_id: prompt.payload.prompt_id,
        value: "copy_code",
      });
      pendingPrompt = await client.waitForEvent(
        (frame) => frame.id === requestId && frame.event === "auth_prompt" &&
          frame.payload.prompt_type === "manual_code",
      );
      assert.equal(pendingPrompt.payload.placeholder, "code#state");
    }

    const cancelled = await client.request(`cancel-${providerId}`, "auth_prompt_result", {
      prompt_id: pendingPrompt.payload.prompt_id,
      cancelled: true,
    });
    assert.equal(cancelled.accepted, true);
    await assert.rejects(login, /cancel/i);
  }
});

test("keeps Codex browser OAuth ready for an intercepted loopback redirect", async () => {
  const client = new BridgeClient();
  const login = client.request(
    "oauth-codex-manual",
    "login_provider",
    {
      provider_id: "openai-codex",
      provider_config_id: "test-openai-codex",
      oauth_flow: "browser",
    },
    15_000,
  );

  const authUrl = await client.waitForEvent(
    (frame) => frame.id === "oauth-codex-manual" && frame.event === "auth_url",
  );
  const manualPrompt = await client.waitForEvent(
    (frame) =>
      frame.id === "oauth-codex-manual" &&
      frame.event === "auth_prompt" &&
      frame.payload.prompt_type === "manual_code",
  );
  assert.match(authUrl.payload.instructions, /authentication window/i);
  assert.equal(manualPrompt.payload.placeholder, "http://localhost:...");

  const state = new URL(authUrl.payload.url).searchParams.get("state");
  assert.equal(new URL(authUrl.payload.url).searchParams.get("redirect_uri"), "http://localhost:1455/auth/callback");

  const cancelled = await client.request("oauth-codex-cancel", "auth_prompt_result", {
    prompt_id: manualPrompt.payload.prompt_id,
    cancelled: true,
  });
  assert.equal(cancelled.accepted, true);
  await assert.rejects(login, /cancel/i);
});

test("uses Pi provider-specific API key login prompts", async () => {
  const client = new BridgeClient();

  const openAILogin = client.request("api-key-openai", "login_provider", {
    provider_id: "openai",
    provider_config_id: `test-${"openai"}`,
    auth_method: "api_key",
  });
  const openAIPrompt = await client.waitForEvent(
    (frame) =>
      frame.id === "api-key-openai" &&
      frame.event === "auth_prompt" &&
      frame.payload.message === "Enter OpenAI API key",
  );
  await client.request("api-key-openai-result", "auth_prompt_result", {
    prompt_id: openAIPrompt.payload.prompt_id,
    value: "openai-test-key",
  });
  const openAIResult = await openAILogin;
  assert.equal(openAIResult.auth_method, "api_key");
  assert.equal(openAIResult.api_key, "openai-test-key");

  const cloudflareLogin = client.request("api-key-cloudflare", "login_provider", {
    provider_id: "cloudflare-ai-gateway",
    provider_config_id: `test-${"cloudflare-ai-gateway"}`,
    auth_method: "api_key",
  });
  const cloudflareAnswers = [
    ["Enter Cloudflare API key", "cloudflare-test-key"],
    ["Enter Cloudflare account ID", "account-id"],
    ["Enter Cloudflare AI Gateway ID", "gateway-id"],
  ];
  for (const [message, value] of cloudflareAnswers) {
    const prompt = await client.waitForEvent(
      (frame) =>
        frame.id === "api-key-cloudflare" &&
        frame.event === "auth_prompt" &&
        frame.payload.message === message,
    );
    await client.request(`cloudflare-${value}`, "auth_prompt_result", {
      prompt_id: prompt.payload.prompt_id,
      value,
    });
  }
  const cloudflareResult = await cloudflareLogin;
  assert.equal(cloudflareResult.api_key, "cloudflare-test-key");
  assert.deepEqual(cloudflareResult.provider_env, {
    CLOUDFLARE_ACCOUNT_ID: "account-id",
    CLOUDFLARE_GATEWAY_ID: "gateway-id",
  });

  const bedrockLogin = client.request("api-key-bedrock", "login_provider", {
    provider_id: "amazon-bedrock",
    provider_config_id: `test-${"amazon-bedrock"}`,
    auth_method: "api_key",
  });
  const bedrockPrompt = await client.waitForEvent(
    (frame) =>
      frame.id === "api-key-bedrock" &&
      frame.event === "auth_prompt" &&
      frame.payload.prompt_type === "select",
  );
  assert.deepEqual(
    bedrockPrompt.payload.options.map((option) => option.id),
    ["bearer-token", "aws-profile", "credential-chain"],
  );
  await client.request("api-key-bedrock-cancel", "auth_prompt_result", {
    prompt_id: bedrockPrompt.payload.prompt_id,
    cancelled: true,
  });
  await assert.rejects(bedrockLogin, /cancel/i);
});

test("rejects non-OpenAI custom Pi APIs", async () => {
  const client = new BridgeClient();
  for (const piApi of ["anthropic-messages", "google-vertex", "openai-responses"]) {
    await assert.rejects(
      client.request(`custom-${piApi}`, "complete_once", {
        model_config: {
          provider_type: "custom",
          provider_config_id: `custom-${piApi}`,
          pi_provider_id: "custom-test",
          pi_api: piApi,
          model_id: "custom-model",
          base_url: "http://127.0.0.1:1/v1",
        },
        messages: [userMessage("hello")],
      }),
      /Unsupported custom Pi API/,
    );
  }
});


test("streams real bash bytes once with per-command ownership and retained ordering", async (t) => {
  const home = await mkdtemp(join(tmpdir(), "aether-observer-"));
  t.after(() => rm(home, { recursive: true, force: true }));
  const client = new BridgeClient({ HOME: home, USERPROFILE: home });
  const run = client.request("observer-turn", "run_turn", {
    ...turnPayload("observer-session", [userMessage("run both commands")], fauxConfig({
      faux_response: "finished",
      faux_tool_calls: [
        { id: "first-command", name: "bash", arguments: { command: "printf 'first你好'; sleep 0.1; printf 'end'" } },
        { id: "second-command", name: "bash", arguments: { command: "printf 'second'; exit 7" } },
      ],
    })),
    workspace_directory: home,
    platform: "ios",
    observe_computer: true,
  });
  const firstChunk = await client.waitForEvent(frame => frame.id === "observer-turn" && frame.event === "process_chunk");
  assert.equal(firstChunk.payload.session_id, "observer-session");
  await run;
  const events = client.events.filter(frame => frame.id === "observer-turn" && frame.event.startsWith("process_"));
  assert.equal(events.filter(frame => frame.event === "process_start").length, 2);
  for (const [id, expected, code] of [["first-command", "first你好end", 0], ["second-command", "second", 7]]) {
    const owned = events.filter(frame => frame.payload.tool_call_id === id);
    assert.equal(owned[0].event, "process_start");
    assert.equal(owned.at(-1).event, "process_end");
    assert.equal(owned.at(-1).payload.exit_code, code);
    const chunks = owned.filter(frame => frame.event === "process_chunk");
    assert.deepEqual(chunks.map(frame => frame.payload.sequence), chunks.map((_, i) => i));
    assert.equal(Buffer.concat(chunks.map(frame => Buffer.from(frame.payload.bytes_base64, "base64"))).toString(), expected);
    assert.ok(owned.every(frame => frame.payload.execution_id === `observer-turn:${id}`));
  }
  assert.ok(client.events.some(frame => frame.id === "observer-turn" && frame.event === "context_usage"));
  // Reusing the same persisted session without opt-in must restore the original tool path.
  await client.request("observer-disabled", "run_turn", {
    ...turnPayload("observer-session", [userMessage("run without observation")], fauxConfig({
      faux_response: "finished",
      faux_tool_calls: [{ id: "disabled-command", name: "bash", arguments: { command: "printf disabled" } }],
    })),
    platform: "ios", workspace_directory: home,
  });
  assert.ok(!client.events.some(frame => frame.id === "observer-disabled" &&
    (frame.event.startsWith("process_") || frame.event === "context_usage")));
});


test("ordinary sessions never emit computer or context observer events", async (t) => {
  const home = await mkdtemp(join(tmpdir(), "aether-no-observer-"));
  t.after(() => rm(home, { recursive: true, force: true }));
  const client = new BridgeClient({ HOME: home, USERPROFILE: home });
  for (const [index, options] of [{ platform: "ios" }, { platform: "android" }, { platform: "android", observe_computer: true }].entries()) {
    await client.request(`ordinary-${index}`, "run_turn", {
      ...turnPayload(`ordinary-${index}`, [userMessage("run a command")], fauxConfig({
        faux_response: "finished",
        faux_tool_calls: [{ id: "ordinary-command", name: "bash", arguments: { command: "printf original" } }],
      })),
      ...options, workspace_directory: home,
    });
  }
  assert.ok(!client.events.some(frame => frame.event.startsWith("process_") || frame.event === "context_usage"));
});

test("enriches opaque OpenAI connection errors with the real transport cause and emits fetch_error diagnostics", async (t) => {
  const closedServer = createServer();
  await new Promise((resolve) => closedServer.listen(0, "127.0.0.1", resolve));
  const { port } = closedServer.address();
  await new Promise((resolve) => closedServer.close(resolve));

  const home = await mkdtemp(join(tmpdir(), "aether-conn-err-"));
  t.after(() => rm(home, { recursive: true, force: true }));
  const client = new BridgeClient({
    HOME: home,
    USERPROFILE: home,
    AETHER_PI_BRIDGE_DEBUG: "",
    PI_BRIDGE_DEBUG: "",
  });

  const result = await client.request("conn-err-once", "complete_once", {
    model_config: {
      provider_type: "builtin",
      provider_config_id: "test-openai-conn-err",
      pi_provider_id: "openai",
      pi_api: "builtin",
      model_id: "gpt-4.1-mini",
      base_url: `http://127.0.0.1:${port}/v1?api_key=secret-in-query`,
      api_key: "sk-test-key",
      max_retries: 0,
    },
    messages: [userMessage("ping")],
    stream: false,
    max_retries: 0,
  });

  assert.equal(result.stop_reason, "error");
  assert.match(result.error_message, /^Connection error: /i);
  assert.match(result.error_message, /ECONNREFUSED|fetch failed/i);
  assert.doesNotMatch(result.error_message, /secret-in-query/);
  assert.match(client.stderr, /\[pi-bridge\] fetch_error /);
  assert.match(client.stderr, /\[pi-bridge\] complete_once_error /);
  assert.match(client.stderr, /ECONNREFUSED/);
  assert.doesNotMatch(client.stderr, /secret-in-query/);
});
