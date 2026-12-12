# Base Sepolia signing experiment
Only EIP-1193 browser-wallet integration. The existing wallet holds the keys and asks the user to approve the native test ETH transfer. No seed, private key, mainnet transaction, ERC-20 approval, swap, buy/sell or bridge integration is present. The module is not loaded by the live public website.

Run automated tests from this directory with `node sepolia.test.mjs`. These tests mock the provider and broadcast nothing. Before release, test with a real browser wallet on Base Sepolia, verify the chain and receipt independently, and test rejecting approval and changing networks. The execution fee estimate is not a maximum fee guarantee; the external wallet shows the transaction that it will actually sign.

Next, add explicit amount and fee review for Base swaps, simulate the exact route before requesting approval, and verify the result from a public receipt. Fiat buy/sell needs separate provider onboarding and regional checks.
