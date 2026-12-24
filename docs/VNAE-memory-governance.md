# VNAE memory governance

VNAE may reclaim only data structures it owns. It must not clear Minecraft's chunk cache, force garbage collection, unload world data, dispose renderer resources, or interfere with Sodium/other mods.

`VnaeBoundedCache` is a byte-accounted LRU cache for small immutable VYRO metadata. The caller supplies a conservative weight estimator. The cache enforces its budget synchronously on insertion and exposes usage/eviction counters. It has no background thread and performs no periodic scans.

Integration rules:
- Store primitive/immutable metadata only; never retain World, WorldChunk, Entity, texture, GPU, or renderer references.
- Use small explicit budgets and clear the cache on world/session changes.
- Do not call `System.gc()`; Android/JVM controls collection.
- Under memory pressure, stop optional VYRO work first, then evict VYRO-owned cache entries.
- The model runtime must use a separate hard memory budget and be unloadable independently.
