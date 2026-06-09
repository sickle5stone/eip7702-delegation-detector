import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

// ── config ────────────────────────────────────────────────────────────────
// Base mainnet public RPC. Override with: RPC_URL=https://base-mainnet.g.alchemy.com/v2/$KEY
val rpcUrl = System.getenv("RPC_URL") ?: "https://mainnet.base.org"

// account to inspect: first CLI arg, else the demo EOA
val account = (args.getOrNull(0) ?: "0x20Bc58Eb1D04b2bFD2f146Cb4E89217459E792B2").lowercase()

// ── known EIP-7702 delegate implementations (address -> human label) ────────
// Verified against Basescan / Etherscan public name tags. Match on the FULL
// 20-byte delegate address, never the "...7702" vanity prefix (many vendors
// mine that prefix, so the prefix alone does not identify a vendor).
val knownDelegates: Map<String, String> = mapOf(
    "0x0000fb7702036ff9f76044a501ac1aa74cbab16b" to "UniversalGaslessDelegate (ERC-7579, Base)",
    "0x69007702764179f14f51cdce752f4f775d74e139" to "Alchemy Modular Account v2",
    "0x63c0c19a282a1b52b07dd5a65b58948a07dae32b" to "MetaMask EIP-7702 Delegator",
    "0x80296ff8d1ed46f8e3c7992664d13b833504c2bb" to "OKX EIP-7702 Delegator",
)

// ── eth_getCode ─────────────────────────────────────────────────────────────
fun getCode(addr: String): String {
    val body = """{"jsonrpc":"2.0","id":1,"method":"eth_getCode","params":["$addr","latest"]}"""
    val resp = HttpClient.newHttpClient().send(
        HttpRequest.newBuilder(URI.create(rpcUrl))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build(),
        HttpResponse.BodyHandlers.ofString(),
    )
    return Regex(""""result":"(0x[0-9a-fA-F]*)"""")
        .find(resp.body())?.groupValues?.get(1) ?: "0x"
}

// ── classify ────────────────────────────────────────────────────────────────
val code = getCode(account)
val isDelegated = code.startsWith("0xef0100")
val delegate = if (isDelegated) "0x" + code.substring(8) else null
val label = delegate?.let { knownDelegates[it.lowercase()] }

fun yn(b: Boolean) = if (b) "YES" else "no"

println("Account              : $account")
println("RPC                  : $rpcUrl")
println("Raw code             : $code")
println("─".repeat(60))
println("Is this account delegated (EIP-7702)? ${yn(isDelegated)}")
if (isDelegated) {
    println("Delegate address                    : $delegate")
    println("Recognized implementation           : ${label ?: "UNKNOWN delegate (not in registry)"}")
}
println("Is this a MetaMask smart account?   ${yn(label?.contains("MetaMask") == true)}")
println("Is this an Alchemy smart account?   ${yn(label?.contains("Alchemy") == true)}")
println("Is this an OKX smart account?       ${yn(label?.contains("OKX") == true)}")
println("Is this a plain EOA (no code)?      ${yn(code == "0x")}")
println("Is this a regular contract?         ${yn(code != "0x" && !isDelegated)}")

// ── proof: byte-by-byte breakdown of the code field ─────────────────────────
if (isDelegated) {
    println("─".repeat(60))
    println("Proof (eth_getCode code field decoded):")
    println("  $code")
    println("  0x       -> hex marker")
    println("  ef       -> EIP-3541 reserved prefix (forbidden for normal code)")
    println("  01       -> EIP-7702 designator magic")
    println("  00       -> version")
    println("  ${code.substring(8)} -> 20-byte delegate address")
}
