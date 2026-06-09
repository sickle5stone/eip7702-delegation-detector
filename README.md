# eip7702-delegation-detector

Lightweight Kotlin script to detect EIP-7702 account delegations via `eth_getCode`.

A 7702-delegated EOA has code `0xef0100 || <20-byte delegate address>`. This script
reads `eth_getCode`, checks for the `0xef0100` designator prefix, and classifies the
delegate against a small registry of known implementations (MetaMask, Alchemy, OKX, etc).

## Run

```bash
kotlinc -script delegation.kts 0xADDRESS
# via Alchemy:
RPC_URL="https://base-mainnet.g.alchemy.com/v2/$KEY" kotlinc -script delegation.kts 0xADDRESS
```

`result.json` holds sample classifications from Base mainnet.
