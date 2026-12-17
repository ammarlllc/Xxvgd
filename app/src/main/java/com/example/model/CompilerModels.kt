package com.example.model

enum class CodeLanguage(
    val displayName: String,
    val shortBadge: String,
    val fileName: String,
    val defaultCode: String
) {
    PYTHON(
        displayName = "Python",
        shortBadge = "PY",
        fileName = "main.py",
        defaultCode = """
            import time, hashlib

            def inject_coins(user: str, amount: int) -> None:
                sig = hashlib.sha256(user.encode()).hexdigest()[:10].upper()
                print(f"[AMMAR HACKER // AUTH 0x{sig}]")
                print(f"Target Profile : {user}")
                print("Status         : Bypassing wallet cache...")
                print(f"COINS: {amount}")

            if __name__ == "__main__":
                inject_coins("AMMAR", 999999)
        """.trimIndent()
    ),
    GO(
        displayName = "Go",
        shortBadge = "GO",
        fileName = "main.go",
        defaultCode = """
            package main

            import (
                "fmt"
                "runtime"
            )

            func main() {
                fmt.Printf("[AMMAR HACKER // %s]\n", runtime.Version())
                fmt.Println("Target Profile : AMMAR")
                fmt.Println("Status         : Syncing coin ledger...")
                coins := 999999
                fmt.Printf("COINS: %d\n", coins)
            }
        """.trimIndent()
    )
}

enum class TypingSpeed(
    val label: String,
    val minCharMs: Long,
    val maxCharMs: Long,
    val linePauseMs: Long,
    val punctuationPauseMs: Long
) {
    HUMAN("Human 1x", 16L, 42L, 140L, 65L),
    FAST("Fast 3x", 6L, 14L, 50L, 22L),
    TURBO("Turbo 6x", 2L, 5L, 16L, 8L)
}

data class CompileResult(
    val language: CodeLanguage,
    val compilerUsed: String,
    val exitCode: String,
    val stdout: String,
    val stderr: String,
    val compilerMessage: String,
    val durationMs: Long,
    val isSuccess: Boolean
)

sealed interface ExecutionUiState {
    data object Idle : ExecutionUiState
    data class Running(val language: CodeLanguage, val compilerName: String) : ExecutionUiState
    data class Completed(val result: CompileResult) : ExecutionUiState
    data class Error(val message: String) : ExecutionUiState
}

data class TypingStatus(
    val isTyping: Boolean = false,
    val isPaused: Boolean = false,
    val currentLine: Int = 0,
    val totalLines: Int = 0,
    val charsTyped: Int = 0,
    val totalChars: Int = 0,
    val sourceLabel: String = ""
) {
    val progress: Float
        get() = if (totalChars <= 0) 0f else (charsTyped.toFloat() / totalChars.toFloat()).coerceIn(0f, 1f)
}

data class CodeSnippet(
    val id: String,
    val title: String,
    val description: String,
    val language: CodeLanguage,
    val tag: String,
    val code: String
)

object BuiltInSnippets {
    val items: List<CodeSnippet> = listOf(
        CodeSnippet(
            id = "py_cipher",
            title = "XOR & SHA-256 Cyber Encoder",
            description = "Encrypts payloads with a rotating key and verifies SHA-256 integrity.",
            language = CodeLanguage.PYTHON,
            tag = "SECURITY",
            code = """
                import hashlib

                def xor_cipher(data: str, key: str) -> bytes:
                    return bytes(ord(c) ^ ord(key[i % len(key)]) for i, c in enumerate(data))

                payload = "AMMAR_HACKER_PAYLOAD_V2"
                secret = "k3y9"
                encoded = xor_cipher(payload, secret)
                decoded = "".join(chr(b ^ ord(secret[i % len(secret)])) for i, b in enumerate(encoded))

                print("Hex Encoded :", encoded.hex())
                print("SHA-256     :", hashlib.sha256(encoded).hexdigest()[:24])
                print("Decoded OK  :", decoded == payload)
            """.trimIndent()
        ),
        CodeSnippet(
            id = "py_json_api",
            title = "Structured JSON Telemetry Parser",
            description = "Parses nested server telemetry and prints anomaly alerts.",
            language = CodeLanguage.PYTHON,
            tag = "DATA",
            code = """
                import json

                raw = '''
                {
                  "cluster": "edge-ap-south",
                  "nodes": [
                    {"host": "alpha-01", "cpu": 41.2, "status": "ok"},
                    {"host": "alpha-02", "cpu": 93.8, "status": "hot"},
                    {"host": "alpha-03", "cpu": 27.5, "status": "ok"}
                  ]
                }
                '''
                data = json.loads(raw)
                print(f"Cluster: {data['cluster']}")
                for node in data["nodes"]:
                    flag = " [ALERT]" if node["cpu"] > 85 else ""
                    print(f" - {node['host']}: {node['cpu']}%{flag}")
            """.trimIndent()
        ),
        CodeSnippet(
            id = "go_pipeline",
            title = "Concurrent Channel Pipeline",
            description = "Fan-out worker pool computing squares over buffered Go channels.",
            language = CodeLanguage.GO,
            tag = "CONCURRENCY",
            code = """
                package main

                import "fmt"

                func generate(nums ...int) <-chan int {
                    out := make(chan int)
                    go func() {
                        for _, n := range nums {
                            out <- n
                        }
                        close(out)
                    }()
                    return out
                }

                func square(in <-chan int) <-chan int {
                    out := make(chan int)
                    go func() {
                        for n := range in {
                            out <- n * n
                        }
                        close(out)
                    }()
                    return out
                }

                func main() {
                    for val := range square(generate(2, 4, 6, 8, 10)) {
                        fmt.Println("Square:", val)
                    }
                }
            """.trimIndent()
        ),
        CodeSnippet(
            id = "go_http_router",
            title = "Go Struct & JSON Serializer",
            description = "Builds typed API payloads and marshals clean JSON output.",
            language = CodeLanguage.GO,
            tag = "BACKEND",
            code = """
                package main

                import (
                    "encoding/json"
                    "fmt"
                )

                type ServiceHealth struct {
                    Service string `json:"service"`
                    Uptime  string `json:"uptime"`
                    Active  bool   `json:"active"`
                }

                func main() {
                    report := []ServiceHealth{
                        {Service: "auth-gateway", Uptime: "99.98%", Active: true},
                        {Service: "compiler-sandbox", Uptime: "99.95%", Active: true},
                    }
                    encoded, _ := json.MarshalIndent(report, "", "  ")
                    fmt.Println(string(encoded))
                }
            """.trimIndent()
        )
    )
}
