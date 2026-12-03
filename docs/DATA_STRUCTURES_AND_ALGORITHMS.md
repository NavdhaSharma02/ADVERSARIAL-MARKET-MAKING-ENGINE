# Data structures and algorithms

## From price to queue
An order book answers two different questions: which price wins, and who wins at that price? AMME uses TreeMap price levels (descending bids, ascending asks), LinkedHashMap FIFO queues within a level, and HashMap ID lookup. A price level insert/remove costs O(log P) for P prices; FIFO head lookup and known-order removal are expected O(1) within a level. A crossing order executes F maker entries, with price-level removal costs as levels empty. Depth of K levels scans their live orders. `expire` scans all live orders and sorts expired entries by arrival sequence; this favors clarity over an expiry heap for the small live book. `orders()` sorts by arrival sequence for deterministic reconciliation.

Example: ask A sells2 at100, then B sells3 at100. A market buy4 executes A2 then B2 at maker price100; B1 remains. A cancellation of B's remaining unit is removed by ID, and cannot later fill. Amend is cancel/replace with a new ID and loses time priority even on size reduction. This is intentionally stricter than some venue policies.

Alternatives: a heap cheaply finds a best price but makes arbitrary cancellation awkward; a dense tick array is fast over a known bounded range but wastes space and needs resizing; specialized primitive trees may reduce boxing but add dependencies. An intrusive queue would reduce allocation, but increases pointer/lifecycle complexity. Benchmark the observed workload before replacing the understandable baseline.

## Identifiers and ordering
An append-only used-ID set rejects reuse after terminal states. Monotonic execution IDs identify unique matches. Deduplication maps in Ledger and FillProcessor distinguish exact duplicates from conflicting same-ID messages. Removing tombstones to save memory would weaken the contract; an exchange session namespace plus bounded replay horizon would be required first. Long counters are ample for the bounded simulator; this is not an unlimited-duration exchange guarantee.

Pending replacement intentions use ArrayDeque because fixed latency preserves due-time ordering. Equal-time intentions retain insertion order. Varying per-message latency would require a priority queue keyed by `(dueTime, sequence)`; this is an explicit extension boundary, not currently a random network simulator.

## Numeric algorithms
Ledger stores aggregate average-cost basis, allocating floor(cost×sold/inventory) and assigning all residual basis on closing sale. BigInteger is used only for safe fee and proportional-allocation intermediates; state remains checked long cents. A buy at100×3 establishes300 basis. Sell1 at105 allocates100, realizes5, leaves200; selling2 at99 realizes−2 and closes basis exactly. Fees remain separate and must be subtracted from realized+unrealized to obtain net equity P&L.

EWMA variance updates once per virtual step: v=.94v+.06Δm², sigma=sqrt(v). Welford moments estimate equity-change variance without subtracting two large squared sums. No-variance Sharpe is null. AS uses log1p(gamma/k) to avoid cancellation at small ratios. Quotes round outward to whole cents; OrderBook also supports configurable positive tick/lot admission. The simulator's default exchange is tick1 cent/lot1 unit.

`OrderBookTest`, `LedgerTest`, `AnalyticsTest` and jqwik properties cover numerical examples, priority, overflow, configurable increments and reconciliation. In an interview, explain the two indexing dimensions before naming Java collections, then state where scanning/sorting dominates at larger live books.
