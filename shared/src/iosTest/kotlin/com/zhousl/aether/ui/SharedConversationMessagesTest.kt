package com.zhousl.aether.ui

import com.zhousl.aether.data.pi.SharedHostToolResult
import com.zhousl.aether.data.pi.SharedPiHostToolCall
import com.zhousl.aether.data.pi.SharedPiTurnResult
import com.zhousl.aether.data.pi.SharedPiUsage
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SharedConversationMessagesTest {
    @Test
    fun retryFourthTurnKeepsOnlyAncestorsAndPreservesBothBranches() {
        val original = (1..5).flatMap { turn ->
            listOf(
                SharedChatMessage(id = "u$turn", text = "user $turn", fromUser = true),
                SharedChatMessage(id = "a$turn", text = "answer $turn", fromUser = false, responseGroupId = "u$turn"),
            )
        }
        val plan = buildSharedAssistantRetryPlan(original, "a4")!!
        val replacement = plan.userMessage.copy(id = "u4-retry")
        val branched = createEditedSharedMessageBranch(original, plan.userMessage.id, replacement)!!
        assertEquals(listOf("u1", "a1", "u2", "a2", "u3", "a3", "u4-retry"), branched.map { it.id })
        assertEquals("a3", plan.piBranchMessageId)
        val completed = branched + SharedChatMessage(id = "a4-retry", text = "new answer", fromUser = false)
        val restored = switchSharedUserMessageBranch(completed, "u4-retry", 0)!!
        assertEquals(original.map { it.id }, restored.map { it.id })
        assertEquals(completed.map { it.id }, switchSharedUserMessageBranch(restored, "u4", 1)!!.map { it.id })
    }

    @Test
    fun finalReasoningFallbackPrecedesAlreadyStreamedAnswer() {
        val message = SharedChatMessage(text = "", fromUser = false)
            .appendAssistantTextDelta("Answer")
            .withAssistantResultFallback(
                SharedPiTurnResult(assistantText = "Answer", reasoningText = "Reasoning"),
            )

        assertIs<SharedAssistantResponseBlock.Reasoning>(message.responseBlocks[0])
        assertIs<SharedAssistantResponseBlock.Text>(message.responseBlocks[1])
    }

    @Test
    fun legacyFinalReasoningAfterAnswerIsNormalized() {
        val text = SharedAssistantResponseBlock.Text("text", "Answer")
        val reasoning = SharedAssistantResponseBlock.Reasoning(
            "reasoning",
            SharedReasoningTrace("reasoning", rawText = "Reasoning"),
        )

        assertEquals(
            listOf(reasoning, text),
            listOf(text, reasoning).normalizeSharedFinalReasoningOrder(),
        )
    }

    @Test
    fun leakedLegacyOffReasoningIsRemovedWithoutDroppingToolTraces() {
        val leaked = SharedAssistantResponseBlock.Reasoning(
            "leaked",
            SharedReasoningTrace(
                "leaked",
                rawText = "Hidden reasoning",
                chunks = listOf(
                    SharedReasoningSummaryChunk(
                        id = "summary",
                        title = "Hidden summary",
                        detail = "Summarized hidden reasoning",
                    ),
                ),
            ),
        )
        val toolTrace = SharedAssistantResponseBlock.Reasoning(
            "tool",
            SharedReasoningTrace(
                "tool",
                toolInvocations = listOf(SharedChatToolInvocation("call", "read", "Read file")),
            ),
        )

        assertEquals(
            listOf(SharedAssistantResponseBlock.ToolGroup("tool", toolTrace.trace.toolInvocations)),
            listOf(leaked, toolTrace).removeLeakedSharedReasoning(persistedReasoningText = ""),
        )
        assertEquals(
            listOf(leaked),
            listOf(leaked).removeLeakedSharedReasoning(persistedReasoningText = "Visible reasoning"),
        )
    }

    @Test
    fun disabledReasoningKeepsToolsAndAllVisibleTextBlocks() {
        val tool = SharedChatToolInvocation("call", "bash", "Run command")
        val message = SharedChatMessage(text = "", fromUser = false)
            .appendAssistantTextDelta("Intermediate answer")
            .copy(
                responseBlocks = listOf(
                    SharedAssistantResponseBlock.Text("draft", "Intermediate answer"),
                    SharedAssistantResponseBlock.Reasoning(
                        "reasoning",
                        SharedReasoningTrace(
                            "reasoning",
                            rawText = "Hidden reasoning",
                            toolInvocations = listOf(tool),
                        ),
                    ),
                    SharedAssistantResponseBlock.Text("final", "Final answer"),
                ),
            )
            .withoutSharedAssistantReasoning()

        assertEquals("Intermediate answerFinal answer", message.text)
        assertEquals("", message.reasoningText)
        assertEquals(
            listOf(
                SharedAssistantResponseBlock.Text("draft", "Intermediate answer"),
                SharedAssistantResponseBlock.ToolGroup("reasoning", listOf(tool)),
                SharedAssistantResponseBlock.Text("final", "Final answer"),
            ),
            message.responseBlocks,
        )
    }

    @Test
    fun autoRetryRetainsBothAttemptsAndReasoningWhenFinalized() {
        val firstReasoning = "First attempt reasoning".repeat(1_000)
        val message = SharedChatMessage(text = "", fromUser = false)
            .appendAssistantReasoningDelta(firstReasoning, 100L)
            .appendAssistantTextDelta("First partial answer")
            .withStreamingStatus("Reconnecting... 1/3", "stream dropped")
            .completePendingReconnect()
            .appendAssistantReasoningDelta("Second reasoning", 200L)
            .appendAssistantTextDelta("Second answer")
            .withAssistantTextResultFallback(SharedPiTurnResult(assistantText = "Second answer"))
        assertEquals(listOf("First partial answer", "Second answer"),
            message.responseBlocks.filterIsInstance<SharedAssistantResponseBlock.Text>().map { it.text })
        assertEquals(firstReasoning,
            message.responseBlocks.filterIsInstance<SharedAssistantResponseBlock.Reasoning>().first().trace.rawText)
        val restored = listOf(message).toPersistedMessages().single().toSharedChatMessage()
        assertEquals(message.responseBlocks, restored.responseBlocks)
        assertEquals(listOf("First partial answer", "Second answer"),
            message.withoutSharedAssistantReasoning().responseBlocks
                .filterIsInstance<SharedAssistantResponseBlock.Text>().map { it.text })
    }

    @Test
    fun retryFinalPayloadWithoutDeltasDoesNotOverwriteEarlierAttempt() {
        val message = SharedChatMessage(text = "", fromUser = false)
            .appendAssistantTextDelta("First partial answer")
            .withStreamingStatus("Reconnecting... 1/3", "stream dropped")
            .completePendingReconnect()
            .withAssistantTextResultFallback(SharedPiTurnResult(assistantText = "Recovered answer"))
        assertEquals(listOf("First partial answer", "Recovered answer"),
            message.responseBlocks.filterIsInstance<SharedAssistantResponseBlock.Text>().map { it.text })
    }

    @Test
    fun reconnectStatusCompletesInPlaceBeforeLaterResponseBlocks() {
        val reconnecting = SharedChatMessage(
            text = "",
            fromUser = false,
            responseBlocks = listOf(SharedAssistantResponseBlock.Text("before", "Before")),
        ).withStreamingStatus("Reconnecting... 3/5", "timed out")
        val completed = reconnecting.completePendingReconnect().copy(
            responseBlocks = reconnecting.completePendingReconnect().responseBlocks +
                SharedAssistantResponseBlock.ToolGroup(
                    "after",
                    listOf(SharedChatToolInvocation(id = "tool", name = "read", summary = "Reading")),
                ),
        )

        val status = completed.responseBlocks[1] as SharedAssistantResponseBlock.Status
        assertEquals("Reconnected 3/5", status.text)
        assertEquals("timed out", status.detail)
        assertTrue(completed.responseBlocks[2] is SharedAssistantResponseBlock.ToolGroup)
    }

    @Test
    fun pendingWorkVisibilityMatchesAndroidResponseBlockRules() {
        assertFalse(emptyList<SharedAssistantResponseBlock>().hasVisibleSharedPendingWork())
        assertFalse(
            listOf(SharedAssistantResponseBlock.Text(id = "blank", text = ""))
                .hasVisibleSharedPendingWork(),
        )
        assertTrue(
            listOf(SharedAssistantResponseBlock.Text(id = "text", text = "answer"))
                .hasVisibleSharedPendingWork(),
        )
        assertTrue(
            listOf(
                SharedAssistantResponseBlock.Reasoning(
                    id = "reasoning",
                    trace = SharedReasoningTrace(id = "trace", latestStatusText = "Thinking"),
                ),
            ).hasVisibleSharedPendingWork(),
        )
        assertTrue(
            listOf(
                SharedAssistantResponseBlock.ToolGroup(
                    id = "tools",
                    tools = listOf(
                        SharedChatToolInvocation(id = "tool", name = "read", summary = "Reading"),
                    ),
                ),
            ).hasVisibleSharedPendingWork(),
        )
    }

    @Test
    fun browserToolsAreSeparatedFromRegularAssistantWork() {
        val browser = SharedChatToolInvocation(
            id = "browser-1",
            name = "browser",
            summary = "Opening page",
            outputJson = """{"preview_path":"/workspace/.aether/browser-previews/browser-1.png","url":"https://example.com","title":"Example","width":390,"height":844,"stdout":"Opened page"}""",
            isRunning = false,
        )
        val regular = SharedChatToolInvocation(id = "read-1", name = "read", summary = "Reading")
        val message = SharedChatMessage(
            text = "done",
            fromUser = false,
            tools = listOf(browser, regular),
            responseBlocks = listOf(
                SharedAssistantResponseBlock.ToolGroup("group", listOf(browser, regular)),
            ),
        )

        assertEquals(listOf(browser), message.sharedBrowserTools())
        val filtered = message.withoutSharedBrowserTools()
        assertEquals(listOf(regular), filtered.tools)
        assertEquals("", filtered.reasoningText)
        assertEquals(listOf(regular), (filtered.responseBlocks.single() as SharedAssistantResponseBlock.ToolGroup).tools)
        val state = browser.sharedStoredBrowserDisplayState()
        assertEquals("/workspace/.aether/browser-previews/browser-1.png", state.previewPath)
        assertEquals("Example", state.title)
        assertEquals(390, state.width)
    }

    @Test
    fun browserReplayKeepsEveryPersistedFrame() {
        val first = SharedChatToolInvocation(
            id = "browser-1",
            name = "browser",
            summary = "Opened first page",
            outputJson = """{"ok":true,"preview_path":"/tmp/first.png","width":820,"height":1180}""",
            isRunning = false,
        )
        val second = SharedChatToolInvocation(
            id = "browser-2",
            name = "browser",
            summary = "Opened second page",
            outputJson = """{"ok":true,"screenshot_base64":"cG5n","width":820,"height":1180}""",
            isRunning = false,
        )
        val message = SharedChatMessage(
            text = "",
            fromUser = false,
            tools = listOf(first, second),
        )

        val frames = message.sharedBrowserReplayFrames()
        assertEquals(listOf(first, second), frames.map(SharedBrowserReplayFrame::tool))
        assertEquals("cG5n", frames.last().displayState.screenshotBase64)
    }

    @Test
    fun streamingReasoningSuppressesStandaloneThinkingFallback() {
        assertFalse(
            shouldShowSharedThinkingFallback(
                SharedChatMessage(
                    text = "",
                    fromUser = false,
                    reasoningText = "Inspecting the page",
                    isStreaming = true,
                ),
            ),
        )
        assertTrue(
            shouldShowSharedThinkingFallback(
                SharedChatMessage(text = "", fromUser = false, isStreaming = true),
            ),
        )
    }

    @Test
    fun initialThinkingStatusDoesNotDuplicateVisibleReasoningWork() {
        val visibleReasoning = SharedChatMessage(
            text = "",
            fromUser = false,
            status = "Thinking",
            responseBlocks = listOf(
                SharedAssistantResponseBlock.Reasoning(
                    id = "reasoning",
                    trace = SharedReasoningTrace(id = "trace", latestStatusText = "Reading file"),
                ),
            ),
        )
        assertFalse(shouldShowSharedGenerationStatus(visibleReasoning))
        assertTrue(shouldShowSharedGenerationStatus(visibleReasoning.copy(status = "Reconnecting... 1/5")))
    }

    @Test
    fun browserCardConsumesItsReasoningBlockWithoutHidingOtherWork() {
        val browser = SharedChatToolInvocation(id = "browser", name = "browser", summary = "Opening")
        val read = SharedChatToolInvocation(id = "read", name = "read", summary = "Reading")
        val message = SharedChatMessage(
            text = "",
            fromUser = false,
            responseBlocks = listOf(
                SharedAssistantResponseBlock.Reasoning(
                    id = "browser-reasoning",
                    trace = SharedReasoningTrace(
                        id = "browser-trace",
                        latestStatusText = "Opening the page",
                        toolInvocations = listOf(browser),
                    ),
                ),
                SharedAssistantResponseBlock.Reasoning(
                    id = "browser-follow-up",
                    trace = SharedReasoningTrace(
                        id = "browser-follow-up-trace",
                        latestStatusText = "Inspecting the rendered page",
                    ),
                ),
                SharedAssistantResponseBlock.Reasoning(
                    id = "mixed-reasoning",
                    trace = SharedReasoningTrace(
                        id = "mixed-trace",
                        latestStatusText = "Reading the result",
                        toolInvocations = listOf(browser, read),
                    ),
                ),
            ),
        )

        val filtered = message.withoutSharedBrowserTools()
        assertEquals(1, filtered.responseBlocks.size)
        val retained = assertIs<SharedAssistantResponseBlock.Reasoning>(filtered.responseBlocks.single())
        assertEquals(listOf(read), retained.trace.toolInvocations)
    }

    @Test
    fun runningWorkDurationUsesEarliestValidBlockTimestampAndOneSecondFloor() {
        val blocks = listOf(
            SharedAssistantResponseBlock.ToolGroup(
                id = "tools",
                tools = listOf(
                    SharedChatToolInvocation(
                        id = "later",
                        name = "read",
                        summary = "Reading",
                        startedAtMillis = 1_700_000_005_000L,
                    ),
                ),
            ),
            SharedAssistantResponseBlock.Reasoning(
                id = "reasoning",
                trace = SharedReasoningTrace(
                    id = "trace",
                    startedAtMillis = 1_700_000_002_000L,
                ),
            ),
        )

        val startedAt = blocks.sharedWorkStartedAtMillis(1_700_000_004_000L)
        assertEquals(1_700_000_002_000L, startedAt)
        assertEquals(
            3_000L,
            sharedRunningWorkDurationMillis(startedAt, nowMillis = 1_700_000_005_000L),
        )
        assertEquals(
            1_000L,
            sharedRunningWorkDurationMillis(startedAt, nowMillis = 1_700_000_002_100L),
        )
    }

    @Test
    fun completedWorkDurationUsesMessageTurnBoundsInsteadOfFallbackDuration() {
        assertEquals(
            10_000L,
            sharedCompletedWorkDurationMillis(
                startedAtMillis = 1_700_000_090_000L,
                completedAtMillis = 1_700_000_100_000L,
                fallbackDurationMillis = 90_000L,
            ),
        )
        assertEquals(
            5_000L,
            sharedCompletedWorkDurationMillis(
                startedAtMillis = 0L,
                completedAtMillis = null,
                fallbackDurationMillis = 5_000L,
            ),
        )
    }

    @Test
    fun toolPresentationMatchesAndroidToolNames() {
        assertEquals(SharedToolPresentation.Generic, sharedToolPresentation("web_fetch"))
        assertEquals(SharedToolPresentation.Generic, sharedToolPresentation("fetch_web_url"))
        assertEquals(SharedToolPresentation.Generic, sharedToolPresentation("web_search"))
        assertEquals(SharedToolPresentation.Generic, sharedToolPresentation("tavily_search"))
        assertEquals(SharedToolPresentation.Generic, sharedToolPresentation(" TAVILY_SEARCH "))
    }

    @Test
    fun toolInvocationDetailMatchesAndroidCommandAndOutputRules() {
        val noOutput = "No output"
        val truncated = "Content truncated for readability."
        fun detail(tool: SharedChatToolInvocation) = formatSharedToolInvocationDetail(
            tool = tool,
            noOutputLabel = noOutput,
            contentTruncatedLabel = truncated,
            exitCodeLabel = { "Exit code: $it" },
        )

        assertEquals(
            SharedToolInvocationDetail("read /workspace/note.txt (offset=4, limit=20)", noOutput),
            detail(
                SharedChatToolInvocation(
                    id = "read",
                    name = "read",
                    summary = "ignored",
                    argumentsJson = """{"path":"/workspace/note.txt","offset":4,"limit":20}""",
                    isRunning = false,
                ),
            ),
        )
        assertEquals(
            "standard output\n\nstderr: standard error",
            detail(
                SharedChatToolInvocation(
                    id = "bash",
                    name = "bash",
                    summary = "",
                    argumentsJson = """{"command":"printf test"}""",
                    outputJson = """{"stdout":"standard output","stderr":"standard error","exit_code":1}""",
                    isRunning = false,
                ),
            ).result,
        )
        assertEquals(
            "Exit code: 7",
            detail(
                SharedChatToolInvocation(
                    id = "exit",
                    name = "bash",
                    summary = "",
                    argumentsJson = """{"command":"false"}""",
                    outputJson = """{"exit_code":7}""",
                    isRunning = false,
                ),
            ).result,
        )
        assertEquals(
            "Page body\n\n$truncated",
            detail(
                SharedChatToolInvocation(
                    id = "fetch",
                    name = "fetch_web_url",
                    summary = "",
                    argumentsJson = """{"url":"https://example.com"}""",
                    outputJson = """{"markdown":"Page body","truncated":true}""",
                    isRunning = false,
                ),
            ).result,
        )
        assertNull(
            detail(
                SharedChatToolInvocation(
                    id = "running",
                    name = "grep",
                    summary = "",
                    argumentsJson = """{"pattern":"TODO","path":"/workspace"}""",
                ),
            ).result,
        )
        assertEquals(
            """{"ok":true}""",
            detail(
                SharedChatToolInvocation(
                    id = "aether",
                    name = "aether_skill_manage",
                    summary = "",
                    argumentsJson = """{"action":"list"}""",
                    outputJson = """{"ok":true}""",
                    isRunning = false,
                ),
            ).result,
        )
    }

    @Test
    fun webSourceMetadataUsesFetchRedirectAndTavilyFallbacks() {
        val fetch = sharedWebSourceMetadata(
            toolName = "fetch_web_url",
            argumentsJson = """{"url":"https://request.example/start"}""",
            outputJson = """{"request_url":"https://request.example/start","final_url":"https://www.final.example/page"}""",
        )
        assertEquals("final.example", fetch?.domain)
        assertEquals("https://www.final.example/page", fetch?.url)
        assertEquals(
            "https://www.google.com/s2/favicons?domain=final.example&sz=64",
            fetch?.faviconUrl,
        )

        val tavilyResult = sharedWebSourceMetadata(
            toolName = "tavily_search",
            argumentsJson = """{"query":"latest news","include_domains":["docs.example.com"]}""",
            outputJson = """{"results":[]}""",
        )
        assertEquals("docs.example.com", tavilyResult?.domain)
        assertEquals("https://docs.example.com", tavilyResult?.url)

        val queryFallback = sharedWebSourceMetadata(
            toolName = "tavily_search",
            argumentsJson = """{"query":"site:developer.example.org release notes"}""",
            outputJson = "{}",
        )
        assertEquals("developer.example.org", queryFallback?.domain)
    }

    @Test
    fun tokenCountsUseCompactStableFormatting() {
        assertEquals("999", formatSharedTokenCount(999))
        assertEquals("1.0K", formatSharedTokenCount(1_000))
        assertEquals("1.3K", formatSharedTokenCount(1_250))
        assertEquals("1.0M", formatSharedTokenCount(1_000_000))
        assertEquals("2500.0M", formatSharedTokenCount(2_500_000_000))
    }

    @Test
    fun estimatedRequestUsageMatchesAndroidTextAndAttachmentRules() {
        val usage = estimateSharedRequestTokenUsage(
            listOf(
                SharedChatMessage(
                    text = "hello world \u4f60\u597d",
                    fromUser = true,
                    attachments = listOf(
                        SharedChatAttachment(
                            id = "image",
                            name = "photo one.png",
                            mimeType = "image/png",
                            workspacePath = "/workspace/photo-one.png",
                            sizeBytes = 40_000,
                        ),
                        SharedChatAttachment(
                            id = "file",
                            name = "notes.txt",
                            mimeType = "text/plain",
                            workspacePath = "/workspace/notes.txt",
                            sizeBytes = 40,
                        ),
                    ),
                ),
            ),
        )

        assertEquals(102, usage.inputTokens)
        assertEquals(102, usage.totalTokens)
        assertEquals(0, usage.outputTokens)
    }

    @Test
    fun sessionStatsUseVisibleMessagesAndOnlyReportedUsage() {
        val answer = SharedChatMessage(
            text = "answer", fromUser = false,
            tools = listOf(SharedChatToolInvocation("tool", "read", "Read file")),
            usage = SharedPiUsage(
                inputTokens = 10, cachedInputTokens = 7, cacheWriteTokens = 3,
                outputTokens = 5, totalTokens = 25, outputDurationMillisAvailable = false,
            ),
            responseDurationMillis = 1_000,
        )
        val messages = listOf(
            SharedChatMessage(text = "hello", fromUser = true),
            answer,
            answer.copy(displayKind = SharedMessageDisplayKind.CompactStatus),
            answer.copy(displayKind = SharedMessageDisplayKind.HiddenContext),
            SharedChatMessage(text = "estimate", fromUser = false, usage = SharedPiUsage(
                inputTokens = 1_000, totalTokens = 1_000, totalTokensAvailable = false,
                cachedInputTokensAvailable = false,
            )),
        )

        val stats = buildSharedConversationSessionStats(messages)

        assertEquals(1, stats.turns)
        assertEquals(1, stats.steps)
        assertEquals(5.0, stats.tokensPerSecond)
        assertEquals(25L, stats.totalTokens)
        assertEquals(0.35, stats.cacheHitRate)
        assertEquals(1, stats.contextPercent)
    }

    @Test
    fun estimatedFileUsageIsCappedAndNegativeSizesDoNotSubtractTokens() {
        val usage = estimateSharedRequestTokenUsage(
            listOf(
                SharedChatMessage(
                    text = "",
                    fromUser = true,
                    attachments = listOf(
                        SharedChatAttachment(
                            id = "large",
                            name = "large.bin",
                            mimeType = "application/octet-stream",
                            workspacePath = "/workspace/large.bin",
                            sizeBytes = 100_000,
                        ),
                        SharedChatAttachment(
                            id = "unknown",
                            name = "unknown.bin",
                            mimeType = "application/octet-stream",
                            workspacePath = "/workspace/unknown.bin",
                            sizeBytes = -1,
                        ),
                    ),
                ),
            ),
        )

        assertEquals(16_002, usage.inputTokens)
        assertEquals(16_002, usage.totalTokens)
    }

    @Test
    fun compactPercentageMatchesAndroidVisiblePayloadEstimate() {
        val argumentText = "a".repeat(30_000)
        val outputText = "o".repeat(30_000)
        val messages = listOf(
            SharedChatMessage(id = "user", text = "u".repeat(30_000), fromUser = true),
            SharedChatMessage(
                id = "assistant",
                text = "r".repeat(29_996),
                fromUser = false,
                reasoningText = "ignored reasoning",
                tools = listOf(
                    SharedChatToolInvocation(
                        id = "tool",
                        name = "read",
                        summary = "ignored summary",
                        argumentsJson = argumentText,
                        outputJson = outputText,
                    ),
                ),
            ),
        )

        assertEquals(100, sharedCompactContextPercent(messages))
    }

    @Test
    fun autoCompactionKeepsPiReserveBeforeContextIsFull() {
        assertFalse(shouldAutoCompactSharedContext(SharedPiUsage(totalTokens = 111_616), "api", ""))
        assertTrue(shouldAutoCompactSharedContext(SharedPiUsage(totalTokens = 111_617), "api", ""))
        assertFalse(
            shouldAutoCompactSharedContext(
                SharedPiUsage(totalTokens = 127_999),
                "api",
                "",
                contextWindow = 128_000,
                reserveTokens = 0,
            )
        )
    }

    @Test
    fun durationsAndRatesUseCompactStableFormatting() {
        assertEquals("450ms", formatSharedDuration(450))
        assertEquals("1.25s", formatSharedDuration(1_250))
        assertEquals("60.00s", formatSharedDuration(60_000))
        assertEquals("66.00s", formatSharedDuration(65_999))
        assertEquals("1s", formatSharedThoughtDuration(1))
        assertEquals("1min 5s", formatSharedThoughtDuration(65_999))
        assertEquals("1h 1min 1s", formatSharedThoughtDuration(3_661_000))
        assertEquals("12.3", formatSharedDecimal(12.34))
        assertEquals("0.0", formatSharedDecimal(-4.0))
        assertEquals("-", formatSharedDecimal(Double.NaN))
    }

    @Test
    fun attachmentDetailIncludesKnownMetadata() {
        assertEquals("0 B", formatSharedByteCount(0))
        assertEquals("1 KB", formatSharedByteCount(1_024))
        assertEquals("1.5 KB", formatSharedByteCount(1_536))
        assertEquals("1 MB", formatSharedByteCount(1_048_576))
        assertEquals(
            "File | 1.5 KB",
            sharedAttachmentMetaLabel(
                "File",
                SharedChatAttachment(
                    id = "attachment",
                    name = "notes.pdf",
                    mimeType = "application/pdf",
                    workspacePath = "/workspace/notes.pdf",
                    sizeBytes = 1_536,
                ),
            ),
        )
        assertEquals("File | 1.0 KB", sharedAttachmentMetaLabel("File", SharedChatAttachment(
            id = "attachment",
            name = "notes.txt",
            mimeType = "text/plain",
            workspacePath = "/workspace/notes.txt",
            sizeBytes = 1_024,
        )))
        assertEquals("1.6 KB", formatSharedAttachmentSize(1_588))
        assertTrue(
            isLikelySharedTextAttachment(
                SharedChatAttachment("source", "Main.kt", "application/octet-stream", "/workspace/Main.kt"),
            ),
        )
        assertEquals("hello", decodeSharedTextAttachment("hello".encodeToByteArray()))
        assertNull(decodeSharedTextAttachment(byteArrayOf(0, 1, 2)))
    }

    @Test
    fun workspaceLinksResolveFileUrisAndRelativeImages() {
        assertEquals(
            "/workspace/reports/final report.png",
            resolveSharedWorkspacePath("reports/final%20report.png", "/workspace"),
        )
        assertEquals(
            "/root/report.pdf",
            resolveSharedWorkspacePath("file:///root/report.pdf", "/workspace"),
        )
        assertTrue(isSharedWorkspaceFileLink("file:///workspace/report.pdf"))
        assertTrue(isSharedWorkspaceFileLink("aether-local-file://%2Fworkspace%2Freport.pdf"))
        assertFalse(isSharedWorkspaceFileLink("reports/final.pdf"))
        assertFalse(isSharedWorkspaceFileLink("https://example.com/report.pdf"))
        assertNull(resolveSharedWorkspacePath("../secrets.txt", "/workspace"))
        assertNull(resolveSharedWorkspacePath("reports/../../secrets.txt", "/workspace"))
        assertEquals(
            "/workspace/final.png",
            resolveSharedWorkspacePath("reports/../final.png", "/workspace"),
        )
        assertEquals("application/pdf", sharedMimeTypeForPath("/workspace/report.PDF"))
        assertEquals("https://example.com/report", normalizeSharedAssistantLinkTarget("example.com/report"))
        assertEquals("https://www.example.com", normalizeSharedAssistantLinkTarget("www.example.com"))
        assertEquals("mailto:test@example.com", normalizeSharedAssistantLinkTarget("mailto:test@example.com"))
    }

    @Test
    fun dataImagesSupportBase64PercentEncodingAndSvgDetection() {
        val svg = "<svg viewBox=\"0 0 10 10\"><path d=\"M0 0h10v10z\"/></svg>"
        val base64 = kotlin.io.encoding.Base64.encode(svg.encodeToByteArray())
        val decodedSvg = decodeSharedMarkdownDataUrl("data:image/svg+xml;base64,$base64")
        assertEquals(svg, decodedSvg?.bytes?.decodeToString())
        assertEquals("image/svg+xml", decodedSvg?.mimeType)

        val decodedText = decodeSharedMarkdownDataUrl("data:image/svg+xml,%3Csvg%20viewBox%3D%220%200%201%201%22%3E%3C%2Fsvg%3E")
        assertEquals("<svg viewBox=\"0 0 1 1\"></svg>", decodedText?.bytes?.decodeToString())
        assertEquals("image/svg+xml", decodedText?.mimeType)
        assertEquals("image.svg", sharedImagePreviewName(decodedSvg?.mimeType))
    }

    @Test
    fun markdownImagesKeepAndroidAltDestinationAndLayoutAttributes() {
        val image = parseSharedMarkdownImage(
            """![Architecture](<reports/system diagram.png> "overview"){width=75% height=240 max-height=300 fit=cover scroll=yes}""",
        )

        assertEquals("Architecture", image?.altText)
        assertEquals("reports/system diagram.png", image?.url)
        assertEquals(SharedMarkdownMediaWidth.Fraction(0.75f), image?.layout?.width)
        assertEquals(240, image?.layout?.heightDp)
        assertEquals(300, image?.layout?.maxHeightDp)
        assertEquals(SharedMarkdownMediaFit.Cover, image?.layout?.fit)
        assertTrue(image?.layout?.scroll == true)
    }

    @Test
    fun markdownImageLinesAndBadgeGroupsBecomeDedicatedSegments() {
        val badgeLine = "[![Build](https://img.example/build.svg)](https://ci.example) " +
            "![Coverage](https://img.example/coverage.svg)"
        val images = parseSharedMarkdownImageSequence(badgeLine)
        assertEquals(listOf("Build", "Coverage"), images?.map { it.altText })
        assertEquals(
            listOf(
                SharedMarkdownSegment.Markdown("Before"),
                SharedMarkdownSegment.Image(
                    SharedMarkdownImageSpec("Preview", "data:image/png;base64,AA=="),
                ),
                SharedMarkdownSegment.ImageGroup(images!!),
                SharedMarkdownSegment.Markdown("After"),
            ),
            parseSharedMarkdownSegments(
                "Before\n\n![Preview](data:image/png;base64,AA==)\n$badgeLine\n\nAfter",
            ),
        )
    }

    @Test
    fun markdownImageOriginalTargetsAndSvgSanitizingMatchAndroid() {
        assertEquals(
            "https://example.com/image.png",
            sharedMarkdownImageOriginalTarget("https://example.com/image.png", null),
        )
        assertNull(sharedMarkdownImageOriginalTarget("data:image/png;base64,AA==", null))
        assertNull(sharedMarkdownImageOriginalTarget("content://images/1", null))

        val sanitized = sanitizeSharedInlineMarkdownSvg(
            """<?xml version="1.0"?><svg onclick="bad()"><script>alert(1)</script><a href="javascript:bad()" /></svg>""",
        )
        assertFalse(sanitized.contains("script", ignoreCase = true))
        assertFalse(sanitized.contains("onclick", ignoreCase = true))
        assertFalse(sanitized.contains("javascript:", ignoreCase = true))
        assertContains(buildSharedMarkdownBadgeGroupHtml(emptyList()), "max-height:32px")
    }

    @Test
    fun mermaidFencesBecomeRenderedSegmentsAndKeepAndroidLayoutAttributes() {
        val segments = parseSharedMarkdownSegments(
            """
                Before

                ```mermaid {height=420 show-all=true width=640}
                flowchart LR
                  A --> B
                ```

                After
            """.trimIndent()
        )

        assertEquals(3, segments.size)
        assertEquals("Before", assertIs<SharedMarkdownSegment.Markdown>(segments[0]).content.trim())
        val mermaid = assertIs<SharedMarkdownSegment.Mermaid>(segments[1])
        assertEquals("flowchart LR\n  A --> B", mermaid.code)
        assertEquals(420, mermaid.layout.heightDp)
        assertEquals(SharedMarkdownMediaWidth.DpValue(640), mermaid.layout.width)
        assertTrue(mermaid.layout.showAll)
        assertFalse(mermaid.layout.scroll)
        assertNull(mermaid.layout.maxHeightDp)
        assertEquals("After", assertIs<SharedMarkdownSegment.Markdown>(segments[2]).content.trim())
    }

    @Test
    fun nonMermaidFencesStayInMarkdownAndMermaidHtmlReportsHeightAndTap() {
        val segments = parseSharedMarkdownSegments("```kotlin\nval x = 1\n```")
        assertEquals(1, segments.size)
        assertContains(assertIs<SharedMarkdownSegment.Markdown>(segments.single()).content, "```kotlin")

        val html = buildSharedMermaidHtml(
            code = "flowchart LR\nA --> B",
            layout = SharedMarkdownMediaLayout(scroll = true),
            renderError = "Could not render",
            invalidSyntax = "Invalid syntax",
        )
        assertContains(html, "mermaid@10")
        assertContains(html, "postAether('height:'")
        assertContains(html, "postAether('tap')")
        assertContains(html, "flowchart LR")
        assertContains(html, "max-width:none")
    }

    @Test
    fun rawThinkingPreviewOnlySplitsAtToolCalls() {
        val tracker = SharedReasoningTurnTracker()
        val firstText = "a".repeat(220)
        var message = SharedChatMessage(text = "", fromUser = false)
        message = message.appendAssistantReasoningDelta(firstText, 100)
            .appendRawReasoningPreview(firstText, tracker, 100)
        message = message.appendAssistantReasoningDelta(" continued", 200)
            .appendRawReasoningPreview(" continued", tracker, 200)
        tracker.finishRawChunk()
        message = message.withStartedAssistantTool(
            SharedPiHostToolCall("tool", "read", buildJsonObject {}),
            startedAtMillis = 300,
            timelineOrder = tracker.nextTimelineOrder(),
        )
        message = message.appendAssistantReasoningDelta("after tool", 400)
            .appendRawReasoningPreview("after tool", tracker, 400)

        val trace = assertIs<SharedAssistantResponseBlock.Reasoning>(message.responseBlocks.single()).trace
        assertEquals(listOf("Thinking", "Thinking"), trace.chunks.map { it.title })
        assertEquals("a".repeat(200), trace.chunks.first().detail)
        assertEquals(firstText + " continued", trace.chunks.first().rawText)
        assertEquals("after tool", trace.chunks.last().detail)
        assertEquals(listOf(1L, 2L, 3L), sharedReasoningTimelineItems(trace).map { it.sortOrder })
    }

    @Test
    fun streamingEventsPreserveResponseOrderAndCompleteToolJson() {
        val arguments = buildJsonObject {
            put("path", "/workspace/report.json")
            put("options", buildJsonObject {
                put("limit", 3)
                put("include_hidden", true)
            })
        }
        val outputJson = """{"content":[{"type":"text","text":"complete output"}],"meta":{"count":3}}"""
        val call = SharedPiHostToolCall("tool-1", "read", arguments)

        val message = SharedChatMessage(id = "assistant", text = "", fromUser = false)
            .appendAssistantTextDelta("First ")
            .appendAssistantTextDelta("answer")
            .appendAssistantReasoningDelta("Check inputs")
            .withStartedAssistantTool(call)
            .withFinishedAssistantTool("tool-1", SharedHostToolResult(outputJson))
            .appendAssistantTextDelta(" after tool")

        assertEquals("First answer after tool", message.text)
        assertEquals("Check inputs", message.reasoningText)
        assertEquals(3, message.responseBlocks.size)
        assertEquals("First answer", assertIs<SharedAssistantResponseBlock.Text>(message.responseBlocks[0]).text)
        val reasoning = assertIs<SharedAssistantResponseBlock.Reasoning>(message.responseBlocks[1])
        assertEquals("Check inputs", reasoning.trace.rawText)
        val tool = reasoning.trace.toolInvocations.single()
        assertEquals(arguments.toString(), tool.argumentsJson)
        assertEquals(outputJson, tool.outputJson)
        assertFalse(tool.isRunning)
        assertFalse(tool.isError)
        assertEquals(" after tool", assertIs<SharedAssistantResponseBlock.Text>(message.responseBlocks[2]).text)
        assertEquals(tool, message.tools.single())
    }

    @Test
    fun adjacentToolCallsShareAGroupAndErrorsCompleteOnlyTheirCall() {
        val first = SharedPiHostToolCall("first", "read", buildJsonObject { put("path", "/one") })
        val second = SharedPiHostToolCall("second", "read", buildJsonObject { put("path", "/two") })
        val message = SharedChatMessage(text = "", fromUser = false)
            .withStartedAssistantTool(first)
            .withStartedAssistantTool(second)
            .withFinishedAssistantTool("second", SharedHostToolResult("{\"error\":\"denied\"}", true))

        val group = assertIs<SharedAssistantResponseBlock.ToolGroup>(message.responseBlocks.single())
        assertEquals(listOf("first", "second"), group.tools.map { it.id })
        assertTrue(group.tools.first().isRunning)
        assertFalse(group.tools.first().isError)
        assertFalse(group.tools.last().isRunning)
        assertTrue(group.tools.last().isError)
        assertEquals("{\"error\":\"denied\"}", group.tools.last().outputJson)
    }

    @Test
    fun visibleReasoningModelsRouteNativeToolsIntoAReasoningTimeline() {
        val event = com.zhousl.aether.data.pi.SharedPiToolEvent(
            id = "read-1",
            name = "read",
            argumentsJson = "{\"path\":\"/workspace/note.txt\"}",
            isRunning = true,
        )
        val message = SharedChatMessage(text = "", fromUser = false)
            .withAssistantToolEvent(event, routeIntoReasoning = true, nowMillis = 1_000, nowUptimeMillis = 1_000)
        val reasoning = assertIs<SharedAssistantResponseBlock.Reasoning>(message.responseBlocks.single())
        assertEquals("Reading file", reasoning.trace.latestStatusText)
        assertEquals("read-1", reasoning.trace.toolInvocations.single().id)

        val completed = message.withAssistantToolEvent(
            event.copy(outputJson = "{\"stdout\":\"ok\"}", isRunning = false),
            routeIntoReasoning = true,
            nowMillis = 2_000,
            nowUptimeMillis = 2_000,
        )
        val tool = assertIs<SharedAssistantResponseBlock.Reasoning>(completed.responseBlocks.single())
            .trace.toolInvocations.single()
        assertFalse(tool.isRunning)
        assertEquals("Read file", sharedReasoningToolStatus(tool))
        assertEquals("Read file", assertIs<SharedAssistantResponseBlock.Reasoning>(completed.responseBlocks.single()).trace.latestStatusText)
    }

    @Test
    fun reasoningStatusRemainsTheLatestToolAfterSummaryCompletionRace() {
        val message = SharedChatMessage(text = "", fromUser = false)
            .appendAssistantReasoningDelta("inspect", nowMillis = 1_000)
            .withStartedAssistantTool(
                SharedPiHostToolCall("tool", "read", buildJsonObject { put("path", "/notes") }),
                startedAtMillis = 2_000,
                timelineOrder = 2_000,
            )
        val trace = message.activeSharedReasoningTrace()!!
        val chunk = SharedReasoningSummaryChunk("chunk", rawText = "inspect", timelineOrder = 1_000)
        val withChunk = message.withPendingReasoningSummary(
            SharedReasoningSummarySubmission(trace.id, chunk)
        )
        val completed = withChunk.withCompletedReasoningSummary(
            blockId = trace.id,
            chunkId = chunk.id,
            title = "Inspecting notes",
            detail = "I need to inspect the notes.",
        )
        assertEquals("Reading file", completed.activeSharedReasoningTrace()!!.latestStatusText)
    }

    @Test
    fun reasoningSummaryTrackerUsesInitialThresholdThenTimedChunks() {
        val tracker = SharedReasoningTurnTracker()
        val initialText = (1..99).joinToString(" ") { "token$it" } + " \u597d"
        val trace = SharedReasoningTrace(id = "trace", rawText = initialText, startedAtMillis = 1_000)

        val first = tracker.prepareSummary(trace, forceRemaining = false, nowMillis = 2_000)
        assertEquals(initialText, first?.chunk?.rawText)
        assertTrue(first?.chunk?.isPending == true)

        val extended = trace.copy(rawText = "$initialText extra words")
        assertNull(tracker.prepareSummary(extended, forceRemaining = false, nowMillis = 6_999))
        val timed = tracker.prepareSummary(extended, forceRemaining = false, nowMillis = 7_000)
        assertEquals("extra words", timed?.chunk?.rawText)
        assertTrue((timed?.chunk?.timelineOrder ?: 0L) > first.chunk.timelineOrder)
    }

    @Test
    fun reasoningSummaryTrackerCoalescesRequestsWhileOneIsRunning() {
        val tracker = SharedReasoningTurnTracker()

        assertTrue(tracker.beginSummary(forceRemaining = false))
        assertFalse(tracker.beginSummary(forceRemaining = true))

        val followUp = tracker.finishSummary()
        assertTrue(followUp.requested)
        assertTrue(followUp.forceRemaining)
        assertTrue(tracker.beginSummary(forceRemaining = false))
        assertFalse(tracker.finishSummary().requested)
    }

    @Test
    fun directReasoningSummaryDeltasAppendToTheActiveTimelineChunk() {
        val tracker = SharedReasoningTurnTracker()
        var message = SharedChatMessage(text = "", fromUser = false)
            .appendAssistantReasoningDelta("raw reasoning", nowMillis = 1_000)
        message = message.appendDirectAssistantReasoningSummaryDelta("Checking ", tracker, 1_100)
            .appendDirectAssistantReasoningSummaryDelta("inputs", tracker, 1_200)

        val trace = message.activeSharedReasoningTrace()!!
        assertEquals("raw reasoning", trace.rawText)
        assertEquals("Reasoning", trace.chunks.single().title)
        assertEquals("Checking inputs", trace.chunks.single().detail)

        tracker.finishDirectSummaryChunk()
        message = message.appendDirectAssistantReasoningSummaryDelta("Next step", tracker, 1_300)
        assertEquals(2, message.activeSharedReasoningTrace()!!.chunks.size)
    }

    @Test
    fun reasoningTimelineInterleavesSummariesAndToolsByTimelineOrder() {
        val trace = SharedReasoningTrace(
            id = "trace",
            chunks = listOf(
                SharedReasoningSummaryChunk("summary-1", rawText = "one", timelineOrder = 1),
                SharedReasoningSummaryChunk("summary-2", rawText = "two", timelineOrder = 3),
            ),
            toolInvocations = listOf(
                SharedChatToolInvocation("tool", "read", "", timelineOrder = 2),
            ),
        )

        val items = sharedReasoningTimelineItems(trace)
        assertIs<SharedReasoningTimelineItem.Summary>(items[0])
        assertIs<SharedReasoningTimelineItem.Tool>(items[1])
        assertIs<SharedReasoningTimelineItem.Summary>(items[2])
    }

    @Test
    fun reasoningTraceAndToolTimelineSurvivePersistenceMapping() {
        val call = SharedPiHostToolCall("tool", "read", buildJsonObject { put("path", "/notes") })
        val tracker = SharedReasoningTurnTracker()
        var message = SharedChatMessage(id = "assistant", text = "", fromUser = false)
            .appendAssistantReasoningDelta("inspect the available notes", nowMillis = 1_000)
        val trace = message.activeSharedReasoningTrace()!!
        val submission = tracker.prepareSummary(trace, forceRemaining = true, nowMillis = 1_100)!!
        message = message.withPendingReasoningSummary(submission)
            .withCompletedReasoningSummary(
                blockId = submission.blockId,
                chunkId = submission.chunk.id,
                title = "Inspecting notes",
                detail = "I need to read the available notes.",
            )
            .withStartedAssistantTool(call, startedAtMillis = 1_200, timelineOrder = tracker.nextTimelineOrder())
            .withFinishedAssistantTool("tool", SharedHostToolResult("{}"), completedAtMillis = 1_300)
            .completeAssistantReasoning(1_400)

        val restored = listOf(message).toPersistedMessages().single().toSharedChatMessage()
        val restoredTrace = assertIs<SharedAssistantResponseBlock.Reasoning>(restored.responseBlocks.single()).trace
        assertEquals("Inspecting notes", restoredTrace.chunks.single().title)
        assertEquals(1_200L, restoredTrace.toolInvocations.single().startedAtMillis)
        assertEquals(1_300L, restoredTrace.toolInvocations.single().completedAtMillis)
        assertEquals(1_400L, restoredTrace.completedAtMillis)
    }

    @Test
    fun tokenUsageSourceSurvivesPersistenceMapping() {
        val restored = listOf(
            SharedChatMessage(
                id = "assistant",
                text = "answer",
                fromUser = false,
                tokenUsageSource = "estimated",
            ),
        ).toPersistedMessages().single().toSharedChatMessage()

        assertEquals("estimated", restored.tokenUsageSource)
    }

    @Test
    fun reconnectTimelineStatusSurvivesPersistenceMapping() {
        val restored = listOf(
            SharedChatMessage(
                id = "assistant",
                text = "answer",
                fromUser = false,
                responseBlocks = listOf(
                    SharedAssistantResponseBlock.Status(
                        id = "retry",
                        text = "Reconnected 2/5",
                        detail = "connection reset",
                    ),
                    SharedAssistantResponseBlock.Text("answer", "answer"),
                ),
            ),
        ).toPersistedMessages().single().toSharedChatMessage()

        val status = assertIs<SharedAssistantResponseBlock.Status>(restored.responseBlocks[0])
        assertEquals("Reconnected 2/5", status.text)
        assertEquals("connection reset", status.detail)
        assertIs<SharedAssistantResponseBlock.Text>(restored.responseBlocks[1])
    }

    @Test
    fun completedAssistantWorkFoldsForEveryAndroidWorkSignal() {
        fun shouldFold(
            hasOrderedWorkBlocks: Boolean = false,
            hasFallbackReasoningOrTools: Boolean = false,
            hasAttachments: Boolean = false,
            thoughtDurationMillis: Long? = null,
        ) = shouldFoldSharedAssistantWork(
            isStreaming = false,
            text = "answer",
            hasOrderedWorkBlocks = hasOrderedWorkBlocks,
            hasFallbackReasoningOrTools = hasFallbackReasoningOrTools,
            hasAttachments = hasAttachments,
            thoughtDurationMillis = thoughtDurationMillis,
        )

        assertTrue(shouldFold(hasOrderedWorkBlocks = true))
        assertTrue(shouldFold(hasFallbackReasoningOrTools = true))
        assertTrue(shouldFold(hasAttachments = true))
        assertTrue(shouldFold(thoughtDurationMillis = 1_000L))
        assertFalse(shouldFold())
    }

    @Test
    fun streamingOrTextlessAssistantWorkStaysExpanded() {
        assertFalse(
            shouldFoldSharedAssistantWork(
                isStreaming = true,
                text = "answer",
                hasOrderedWorkBlocks = true,
                hasFallbackReasoningOrTools = true,
                hasAttachments = true,
                thoughtDurationMillis = 1_000L,
            ),
        )
        assertFalse(
            shouldFoldSharedAssistantWork(
                isStreaming = false,
                text = "",
                hasOrderedWorkBlocks = true,
                hasFallbackReasoningOrTools = true,
                hasAttachments = true,
                thoughtDurationMillis = 1_000L,
            ),
        )
    }

    @Test
    fun retryPlanCanTargetAnEarlierAssistantReply() {
        val firstUser = SharedChatMessage(id = "u1", text = "first", fromUser = true)
        val firstReply = SharedChatMessage(
            id = "a1",
            text = "first reply",
            fromUser = false,
            responseGroupId = firstUser.id,
        )
        val secondUser = SharedChatMessage(id = "u2", text = "second", fromUser = true)
        val secondReply = SharedChatMessage(
            id = "a2",
            text = "second reply",
            fromUser = false,
            responseGroupId = secondUser.id,
        )
        val messages = listOf(firstUser, firstReply, secondUser, secondReply)

        val plan = buildSharedAssistantRetryPlan(messages, firstReply.id)
        assertEquals(listOf(firstUser), plan?.retainedMessages)
        assertEquals(firstUser, plan?.userMessage)
        assertNull(plan?.piBranchMessageId)
        assertEquals(firstReply.id, buildSharedAssistantRetryPlan(messages, secondReply.id)?.piBranchMessageId)
        assertNull(buildSharedAssistantRetryPlan(messages, firstUser.id))
    }

    @Test
    fun retryBranchSkipsSyntheticCompactionStatus() {
        val firstUser = SharedChatMessage(id = "u1", text = "first", fromUser = true)
        val firstReply = SharedChatMessage(id = "a1", text = "first reply", fromUser = false)
        val compactStatus = SharedChatMessage(
            id = "compact",
            text = "Context compacted",
            fromUser = false,
            displayKind = SharedMessageDisplayKind.CompactStatus,
        )
        val secondUser = SharedChatMessage(id = "u2", text = "second", fromUser = true)
        val secondReply = SharedChatMessage(id = "a2", text = "reply", fromUser = false)
        val messages = listOf(firstUser, firstReply, compactStatus, secondUser)

        assertEquals(firstReply.id, messages.piBranchMessageIdBeforeUserAt(3))
        assertEquals(
            firstReply.id,
            buildSharedAssistantRetryPlan(messages + secondReply, secondReply.id)?.piBranchMessageId,
        )
    }

    @Test
    fun queueSelectionSkipsPendingSteersAndPromotesThemWithAndroidPriority() {
        val steer = SharedPendingTurn(id = "steer", text = "redirect", mode = SharedPendingTurnMode.Steer)
        val queue = SharedPendingTurn(id = "queue", text = "follow up")
        assertEquals(1, listOf(steer, queue).nextSharedQueuedTurnIndex())

        val fallback = steer.fallbackSharedSteerToQueue()
        assertEquals("steer", fallback.id)
        assertEquals("redirect", fallback.text)
        assertEquals(SharedPendingTurnMode.Queue, fallback.mode)
        assertTrue(fallback.promotedFromSteer)

        val promoted = listOf(
            queue,
            steer,
            SharedPendingTurn(id = "steer-2", text = "latest", mode = SharedPendingTurnMode.Steer),
        ).promoteSharedSteersToQueue()
        assertEquals(2, promoted.nextSharedQueuedTurnIndex())
        val afterLatest = promoted.toMutableList().apply { removeAt(2) }
        assertEquals(1, afterLatest.nextSharedQueuedTurnIndex())
        val afterSteers = afterLatest.toMutableList().apply { removeAt(1) }
        assertEquals(0, afterSteers.nextSharedQueuedTurnIndex())
    }

    @Test
    fun pendingTurnPreviewMatchesAndroidSummaryAndLengthLimit() {
        assertEquals(
            "x".repeat(72),
            SharedPendingTurn(text = "  ${"x".repeat(80)}  ").sharedPreviewText(),
        )
        assertEquals(
            "notes.txt",
            SharedPendingTurn(
                text = "",
                attachments = listOf(
                    SharedChatAttachment(
                        id = "file",
                        name = "notes.txt",
                        mimeType = "text/plain",
                        workspacePath = "/workspace/notes.txt",
                    )
                ),
            ).sharedPreviewText(),
        )
    }
}
