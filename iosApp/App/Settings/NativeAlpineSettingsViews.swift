import AetherShared
import Charts
import Foundation
import SwiftUI
import UIKit
import UniformTypeIdentifiers
import QuickLook

struct NativeAlpineSettingsView: View {
    @ObservedObject var model: NativeSettingsModel
    @State private var showsFiles = false
    @State private var showsTerminal = false
    @State private var confirmsReset = false

    var body: some View {
        List {
            Section {
                LabeledContent(model.text("Status", "状态"), value: statusLabel)
                if !model.string(model.alpine, "detail").isEmpty {
                    Text(model.string(model.alpine, "detail")).font(.caption).foregroundStyle(.secondary)
                }
                HStack {
                    Button {
                        model.perform(ready ? "alpine_refresh" : "alpine_initialize")
                    } label: {
                        if busy { ProgressView() } else { Text(ready ? model.text("Ready", "已就绪") : model.text("Initialize", "初始化")) }
                    }
                    .disabled(busy || ready)
                    Spacer()
                    Button { model.perform("alpine_refresh") } label: { Label(model.text("Refresh", "刷新"), systemImage: "arrow.clockwise") }
                        .disabled(busy)
                }
                .buttonStyle(.borderless)
                .listRowSeparator(.hidden, edges: .bottom)
                Button(role: .destructive) { confirmsReset = true } label: { Label(model.text("Reset Alpine Data", "重置 Alpine 数据"), systemImage: "trash") }
                    .disabled(busy)
                if ready && !model.bool(model.alpine, "isDefault") {
                    Button { model.perform("alpine_set_default") } label: { Label(model.text("Use as Default Runtime", "设为默认运行时"), systemImage: "checkmark.circle") }
                }
            } footer: {
                Text(model.text("The Alpine environment stays inside Aether's private app storage.", "Alpine 环境保存在 Aether 的私有应用存储中。"))
            }
            Section(model.text("Open", "打开")) {
                Button { showsTerminal = true } label: { Label(model.text("Terminal", "终端"), systemImage: "terminal") }.disabled(!ready)
                Button { showsFiles = true } label: { Label(model.text("Files", "文件"), systemImage: "folder") }.disabled(!ready)
            }
            Section {
                ForEach(profiles, id: \.nativeID) { profile in
                    HStack(spacing: 12) {
                        VStack(alignment: .leading, spacing: 3) {
                            Text(profileTitle(model.string(profile, "id")))
                            Text(profileSubtitle(model.string(profile, "id"))).font(.caption).foregroundStyle(.secondary)
                            if !model.string(profile, "error").isEmpty {
                                Text(model.string(profile, "error")).font(.caption2).foregroundStyle(.red).lineLimit(2)
                            } else if installing(model.string(profile, "id")) && !model.string(model.alpine, "progress").isEmpty {
                                Text(model.string(model.alpine, "progress")).font(.caption2).foregroundStyle(.tint).lineLimit(1)
                            }
                        }
                        Spacer()
                        Button {
                            model.perform("alpine_install_profile", ["profileId": model.string(profile, "id")])
                        } label: {
                            if installing(model.string(profile, "id")) { ProgressView() }
                            else { Text(model.bool(profile, "installed") ? model.text("Installed", "已安装") : model.text("Install", "安装")) }
                        }
                        .buttonStyle(.bordered)
                        .disabled(!ready || busy || model.bool(profile, "installed"))
                    }
                }
            } header: {
                Text(model.text("Environment Presets", "环境预设"))
            } footer: {
                Text(model.text("Install common development tools into the Alpine environment.", "将常用开发工具安装到 Alpine 环境。"))
            }
        }
        .navigationTitle("Alpine")
        .navigationBarTitleDisplayMode(.inline)
        .sheet(isPresented: $showsFiles) { AlpineFileManagerView(host: AetherRuntimeHost.shared, settings: model) }
        .fullScreenCover(isPresented: $showsTerminal) { NativeAlpineTerminalScreen() }
        .confirmationDialog(model.text("Reset Alpine data?", "重置 Alpine 数据？"), isPresented: $confirmsReset, titleVisibility: .visible) {
            Button(model.text("Reset", "重置"), role: .destructive) { model.perform("alpine_reset") }
        } message: {
            Text(model.text("This removes the runtime and all files stored inside it.", "这会移除运行时及其中保存的全部文件。"))
        }
    }

    private var ready: Bool { model.bool(model.alpine, "ready") }
    private var busy: Bool { !model.string(model.alpine, "operation").isEmpty }
    private var profiles: [[String: Any]] { model.alpine["profiles"] as? [[String: Any]] ?? [] }
    private var statusLabel: String {
        switch model.string(model.alpine, "issue") {
        case "ready": model.text("Ready", "已就绪")
        case "failed": model.text("Failed", "失败")
        default: model.text("Not installed", "未安装")
        }
    }
    private func installing(_ id: String) -> Bool { model.string(model.alpine, "operation") == "install:\(id)" }
    private func profileTitle(_ id: String) -> String {
        switch id {
        case "python": model.text("Python Environment", "Python 环境")
        case "node": model.text("Node Environment", "Node 环境")
        case "git_search": model.text("Git & Search Tools", "Git 与搜索工具")
        default: model.text("SSH Tools", "SSH 工具")
        }
    }
    private func profileSubtitle(_ id: String) -> String {
        switch id { case "python": "python3, pip, virtualenv"; case "node": "nodejs, npm"; case "git_search": "git, ripgrep"; default: "openssh-client" }
    }
}

struct NativeStatisticsView: View {
    @ObservedObject var model: NativeSettingsModel

    var body: some View {
        List {
            Section(model.text("Overview", "概览")) {
                LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 12) {
                    metricTile(model.text("Total tokens", "Token 总量"), formatTokens(long("totalTokens")), "number")
                    metricTile(model.text("Sessions", "会话"), "\(model.int(model.statistics, "sessionCount"))", "bubble.left.and.bubble.right")
                    metricTile(model.text("Average speed", "平均速度"), averageSpeed, "speedometer")
                    metricTile(model.text("Average latency", "平均延迟"), averageLatency, "timer")
                }
                .padding(.vertical, 4)
                .listRowBackground(Color(uiColor: .secondarySystemGroupedBackground))
            }
            if dailyUsage.contains(where: { tokens($0) > 0 }) {
                Section(model.text("Recent 7 days", "最近 7 天")) {
                    Chart(Array(dailyUsage.suffix(7)), id: \.nativeID) { day in
                        BarMark(
                            x: .value(model.text("Day", "日期"), model.string(day, "shortLabel")),
                            y: .value("Tokens", tokens(day))
                        )
                        .foregroundStyle(.tint)
                    }
                    .frame(height: 190)
                    .chartYAxis { AxisMarks(position: .leading) }
                }
            }
            if allDailyUsage.contains(where: { tokens($0) > 0 }) {
                Section(model.text("Token history", "Token 历史")) {
                    Chart(Array(allDailyUsage.suffix(14)), id: \.nativeID) { day in
                        LineMark(
                            x: .value(model.text("Day", "日期"), model.string(day, "shortLabel")),
                            y: .value("Tokens", tokens(day))
                        ).interpolationMethod(.catmullRom).foregroundStyle(.tint)
                        PointMark(
                            x: .value(model.text("Day", "日期"), model.string(day, "shortLabel")),
                            y: .value("Tokens", tokens(day))
                        ).foregroundStyle(.tint)
                    }
                    .frame(height: 190)
                    .chartYAxis { AxisMarks(position: .leading) }
                }
            }
            Section(model.text("Token mix", "Token 构成")) {
                if tokenMixTotal > 0 {
                    Chart(tokenMix, id: \.0) { item in
                        SectorMark(angle: .value("Tokens", item.1), innerRadius: .ratio(0.58), angularInset: 1.5)
                            .foregroundStyle(by: .value(model.text("Type", "类型"), item.0))
                    }
                    .frame(height: 210)
                    .chartLegend(position: .bottom, spacing: 12)
                }
                tokenLine(model.text("Input", "输入"), value: long("inputTokens"), color: .blue)
                tokenLine(model.text("Output", "输出"), value: long("outputTokens"), color: .green)
                tokenLine(model.text("Reasoning", "推理"), value: long("reasoningTokens"), color: .orange)
            }
            Section(model.text("Cache tokens", "缓存 token")) {
                LabeledContent(model.text("Cached read", "缓存读取"), value: optionalTokens("cachedInputTokens"))
                LabeledContent(model.text("Cached write", "缓存写入"), value: optionalTokens("cacheWriteTokens"))
                LabeledContent(model.text("Cache hit rate", "缓存命中率"), value: optionalPercent("cacheHitRate"))
            }
            Section(model.text("History", "历史")) {
                LabeledContent(model.text("Peak day", "峰值日期"), value: peakDay)
                LabeledContent(model.text("Largest turn", "最大单轮"), value: optionalTokens("largestTurnTokens"))
                LabeledContent(model.text("Average turn", "平均单轮"), value: optionalTokens("averageTurnTokens"))
                LabeledContent(model.text("Recorded turns", "已记录轮次"), value: "\(model.int(model.statistics, "turnCount"))")
            }
            if !speedSamples.isEmpty {
                Section(model.text("Recent speed", "近期速度")) {
                    Chart(speedSamples, id: \.nativeID) { sample in
                        BarMark(
                            x: .value(model.text("Sample", "样本"), model.string(sample, "shortLabel")),
                            y: .value("tok/s", (sample["tokensPerSecond"] as? NSNumber)?.doubleValue ?? 0)
                        ).foregroundStyle(.green)
                    }
                    .frame(height: 190)
                    .chartYAxis { AxisMarks(position: .leading) }
                }
            }
        }
        .navigationTitle(model.text("Usage Statistics", "使用统计"))
        .navigationBarTitleDisplayMode(.inline)
        .task { model.perform("refresh_statistics") }
    }

    private var dailyUsage: [[String: Any]] {
        model.statistics["recentDailyTokenUsage"] as? [[String: Any]] ?? []
    }
    private var allDailyUsage: [[String: Any]] {
        model.statistics["allDailyTokenUsage"] as? [[String: Any]] ?? dailyUsage
    }
    private var speedSamples: [[String: Any]] {
        model.statistics["recentSpeedSamples"] as? [[String: Any]] ?? []
    }
    private var tokenMix: [(String, Int64)] {
        [(model.text("Input", "输入"), long("inputTokens")),
         (model.text("Output", "输出"), long("outputTokens")),
         (model.text("Reasoning", "推理"), long("reasoningTokens"))].filter { $0.1 > 0 }
    }
    private var tokenMixTotal: Int64 { tokenMix.reduce(0) { $0 + $1.1 } }

    private func long(_ key: String) -> Int64 {
        (model.statistics[key] as? NSNumber)?.int64Value ?? 0
    }

    private func tokens(_ day: [String: Any]) -> Int64 {
        (day["tokens"] as? NSNumber)?.int64Value ?? 0
    }

    private var averageSpeed: String {
        guard let value = (model.statistics["averageOutputTokensPerSecond"] as? NSNumber)?.doubleValue else {
            return model.text("Unavailable", "暂无")
        }
        return String(format: "%.1f tok/s", value)
    }

    private var averageLatency: String {
        guard let value = (model.statistics["averageFirstTokenLatencyMillis"] as? NSNumber)?.int64Value else {
            return model.text("Unavailable", "暂无")
        }
        return value >= 1_000 ? String(format: "%.1f s", Double(value) / 1_000) : "\(value) ms"
    }

    private var peakDay: String {
        guard let peak = model.statistics["peakDay"] as? [String: Any] else {
            return model.text("Unavailable", "暂无")
        }
        return "\(model.string(peak, "label")) · \(formatTokens((peak["tokens"] as? NSNumber)?.int64Value ?? 0))"
    }

    private func optionalTokens(_ key: String) -> String {
        guard let value = (model.statistics[key] as? NSNumber)?.int64Value else {
            return model.text("Unavailable", "暂无")
        }
        return formatTokens(value)
    }

    private func optionalPercent(_ key: String) -> String {
        guard let value = (model.statistics[key] as? NSNumber)?.doubleValue else {
            return model.text("Unavailable", "暂无")
        }
        return ConversationSessionStatsKt.formatSharedPercent(rate: value)
    }

    private func formatTokens(_ value: Int64) -> String {
        if value >= 1_000_000 { return String(format: "%.1fM", Double(value) / 1_000_000) }
        if value >= 1_000 { return String(format: "%.1fK", Double(value) / 1_000) }
        return "\(value)"
    }

    private func tokenLine(_ label: String, value: Int64, color: Color) -> some View {
        HStack {
            Circle().fill(color).frame(width: 9, height: 9)
            Text(label)
            Spacer()
            Text(formatTokens(value)).foregroundStyle(.secondary)
        }
    }

    private func metricTile(_ title: String, _ value: String, _ icon: String) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Image(systemName: icon).foregroundStyle(.tint)
            Text(value).font(.title3.bold()).lineLimit(1).minimumScaleFactor(0.75)
            Text(title).font(.caption).foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, minHeight: 78, alignment: .leading)
        .padding(12)
    }
}

@MainActor
private final class NativeAlpineTerminalModel: NSObject, ObservableObject, NativeRuntimeProcessListener {
    @Published var title = "Alpine"
    @Published var status = "Starting Alpine..."
    let terminal = AetherTerminalView(frame: .zero)
    private var processID: Int64 = 0

    override init() {
        super.init()
        terminal.onInput = { [weak self] data in
            guard let self, self.processID > 0 else { return }
            _ = AetherRuntimeHost.shared.writeStdin(processId: self.processID, bytes: data.nativeKotlinBytes)
        }
        terminal.onResize = { [weak self] columns, rows in
            guard let self, self.processID > 0 else { return }
            AetherRuntimeHost.shared.resizeTerminal(processId: self.processID, columns: Int32(columns), rows: Int32(rows))
        }
        terminal.onTitleChanged = { [weak self] title in self?.title = title.isEmpty ? "Alpine" : title }
    }

    func start() {
        guard processID == 0 else { return }
        processID = AetherRuntimeHost.shared.startProcess(
            executable: "/bin/sh",
            arguments: ["-l"],
            environment: ["HOME": "/root", "TERM": "xterm-256color", "AETHER_WORKSPACE": "/workspace"],
            workingDirectory: "/workspace",
            redirectErrorStream: true,
            interactiveTerminal: true,
            remoteDebuggingPipe: false,
            listener: self
        )
        status = processID > 0 ? "" : "Unable to start Alpine shell."
        DispatchQueue.main.async { [weak self] in self?.terminal.focus() }
    }

    func stop() {
        if processID > 0 { AetherRuntimeHost.shared.signal(processId: processID, signal: 15) }
        processID = 0
        terminal.cleanup()
    }

    nonisolated func onStdout(bytes: KotlinByteArray) {
        let data = bytes.nativeData
        DispatchQueue.main.async { [weak self] in self?.terminal.feed(data) }
    }
    nonisolated func onStderr(bytes: KotlinByteArray) { onStdout(bytes: bytes) }
    nonisolated func onExit(exitCode: Int32, signal: Int32) {
        DispatchQueue.main.async { [weak self] in
            self?.processID = 0
            self?.status = "Exited (\(exitCode))"
        }
    }
}

struct NativeAlpineTerminalScreen: View {
    @Environment(\.dismiss) private var dismiss
    @StateObject private var terminal = NativeAlpineTerminalModel()

    var body: some View {
        NavigationStack {
            ZStack {
                NativeAlpineTerminalSurface(view: terminal.terminal).background(Color.black)
                if !terminal.status.isEmpty {
                    Text(terminal.status).foregroundStyle(.secondary).padding()
                }
            }
            .ignoresSafeArea(.keyboard, edges: .bottom)
            .navigationTitle(terminal.title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button("Done") { dismiss() } } }
        }
        .preferredColorScheme(.dark)
        .onAppear { terminal.start() }
        .onDisappear { terminal.stop() }
    }
}

private struct NativeAlpineTerminalSurface: UIViewRepresentable {
    let view: AetherTerminalView
    func makeUIView(context: Context) -> AetherTerminalView { view }
    func updateUIView(_ uiView: AetherTerminalView, context: Context) { uiView.setDarkTheme(true) }
}

private extension Data {
    var nativeKotlinBytes: KotlinByteArray {
        let result = KotlinByteArray(size: Int32(count))
        for (index, byte) in enumerated() { result.set(index: Int32(index), value: Int8(bitPattern: byte)) }
        return result
    }
}

private extension KotlinByteArray {
    var nativeData: Data {
        var result = Data(count: Int(size))
        result.withUnsafeMutableBytes { buffer in
            guard let base = buffer.baseAddress?.assumingMemoryBound(to: UInt8.self) else { return }
            for index in 0..<Int(size) { base[index] = UInt8(bitPattern: get(index: Int32(index))) }
        }
        return result
    }
}
