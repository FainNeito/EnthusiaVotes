# Vote placeholder performance, December 12, 2026

The [SMP slow-tick profile](https://spark.lucko.me/VTq90PzTWc) attributed 6.80% of sampled server-thread time to the votes expansion. Reduce repeat SQL reads while leaving reward delivery and vote writes alone.

Cache player statistics and NameMC status separately at the PlaceholderAPI boundary. Both caches expire after five seconds and retain at most 1,024 players each. Misses still read synchronously. A new vote or verification may take five seconds to appear in downstream placeholders, plus the consumer's own refresh interval. Party counters still read the live service.

On 8a40ea4 the new test failed to compile before the cache was implemented. The test now checks retries after failure, per-player isolation, reuse and expiry. Gradle test and shadowJar passed with 13 tests on JDK 21. The cache releases its lock before reading SQL, so concurrent misses can duplicate a read. It never writes back to the repository.

Local build only. Verify placeholder changes following a vote and compare a second slow-tick profile before claiming an improvement on SMP.
