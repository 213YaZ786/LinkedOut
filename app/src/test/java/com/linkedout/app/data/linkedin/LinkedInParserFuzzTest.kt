package com.linkedout.app.data.linkedin

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * A fixed seed and seeded mutations of each page LinkedOut keeps for its parser tests (profile, company, post, jobs), in
 * the normal test run. Every input either parses or gives null, never throws, and none takes long or allocates far
 * beyond its own size: a regex that is super-linear on a mutation shows here as a slow input.
 * https://github.com/palchrb/vibb-launcher/blob/main/launcher/app/src/test/java/com/kidslauncher/mdm/sms/mms/PduFuzzTest.kt#PduFuzzTest
 */
class LinkedInParserFuzzTest {

    private fun resource(name: String): String = checkNotNull(javaClass.classLoader?.getResourceAsStream("linkedin/$name"))
        .use { it.readBytes().toString(Charsets.UTF_8) }

    // Copies of the pages the parser tests keep inline (their companions are private): ProfilePageParserTest.PAGE,
    // PostPageDocumentTest.page, JobsParserTest.SEARCH and POSTING.
    private val profile = """
        <html><head><script type="application/ld+json">{"@context":"http://schema.org","@graph":[
        {"@type":"DiscussionForumPosting","datePublished":"2026-09-19T17:09:18.838Z","interactionStatistic":[{"@type":"InteractionCounter","interactionType":"http://schema.org/LikeAction","userInteractionCount":162}],"mainEntityOfPage":"https://fr.linkedin.com/posts/someone-a1b2_delivery-activity-7507123671249879040-HLW2","text":"A delivery on Saturday","url":"https://fr.linkedin.com/posts/someone-a1b2_delivery-activity-7507123671249879040-HLW2"},
        {"@type":"Person","name":"Some One","address":{"@type":"PostalAddress","addressLocality":"Paris"}}
        ]}</script></head><body class="public_profile_v3"><h1 class="top-card-layout__title">Some One</h1>
        <h2 class="top-card-layout__headline break-words font-sans text-md leading-open text-color-text">CEO at Google and Alphabet</h2></body></html>
    """.trimIndent()

    private val post = """
        <html><head><link rel="canonical" href="https://fr.linkedin.com/posts/example_cv-activity-7508102288889098240-grq-"></head><body>
        <article class="main-feed-activity-card" data-activity-urn="urn:li:activity:7508102288889098240">
        <a href="https://fr.linkedin.com/in/example?trk=public_post_feed-actor-name">Example Person</a>
        <p class="attributed-text-segment-list__content" data-test-id="main-feed-activity-card__commentary">Looking for a first job.</p>
        <iframe data-id="feed-paginated-document-content" data-native-document-config="{&quot;action&quot;:&quot;init&quot;,&quot;doc&quot;:{&quot;coverPages&quot;:[{&quot;type&quot;:&quot;image&quot;,&quot;config&quot;:{&quot;src&quot;:&quot;https://media.licdn.com/dms/image/v2/X/feedshare-document-cover-images_480/Y/0/1?e=2147483647&amp;v=beta&amp;t=c&quot;}}],&quot;title&quot;:&quot;Example CV &quot;,&quot;totalPageCount&quot;:1,&quot;manifestUrl&quot;:&quot;https://media.licdn.com/dms/document/pl/v2/X/feedshare-document-master-manifest/Z/0/1?e=2147483647&amp;v=beta&amp;t=m&quot;}}" title="Document PDF accessible"></iframe>
        </article></body></html>
    """.trimIndent()

    private val search = """
        <li><div class="base-card relative base-search-card job-search-card" data-entity-urn="urn:li:jobPosting:4455683589" data-row="1">
        <a class="base-card__full-link absolute" href="https://fr.linkedin.com/jobs/view/medical-physicist-at-example-hospital-4455683589?position=1&amp;pageNum=0">
        <span class="sr-only">Medical physicist (M/F)</span></a>
        <div class="search-entity-media"><img class="artdeco-entity-image artdeco-entity-image--square-4" data-delayed-url="https://media.licdn.com/dms/image/v2/X/company-logo_100_100/Y?e=2147483647&amp;v=beta&amp;t=z" alt></div>
        <div class="base-search-card__info"><h3 class="base-search-card__title">
            Medical physicist (M/F)
        </h3><h4 class="base-search-card__subtitle"><a class="hidden-nested-link" href="https://fr.linkedin.com/company/example">
            Example Hospital
        </a></h4><div class="base-search-card__metadata"><span class="job-search-card__location">
            Lyon
        </span><time class="job-search-card__listdate" datetime="2026-07-26">2 months ago</time></div></div></div></li>
    """.trimIndent()

    private val posting = """
        <section class="top-card-layout"><h2 class="top-card-layout__title font-sans topcard__title">Medical physicist (M/F)</h2>
        <h4 class="top-card-layout__second-subline"><div class="topcard__flavor-row">
        <span class="topcard__flavor"><a class="topcard__org-name-link" href="#">
          Example Hospital
        </a></span>
        <span class="topcard__flavor topcard__flavor--bullet">
          Lyon, Auvergne-Rhone-Alpes, France
        </span></div>
        <div class="topcard__flavor-row"><span class="posted-time-ago__text topcard__flavor--metadata">
          2 months ago
        </span></div></h4></section>
        <div class="description__text"><div class="show-more-less-html__markup relative">
        You hold a master's degree?<br><br>Join a modern department.<ul><li>Dosimetry</li><li>Quality control</li></ul>
        </div></div>
        <ul class="description__job-criteria-list">
        <li class="description__job-criteria-item"><h3 class="description__job-criteria-subheader">Seniority level</h3>
        <span class="description__job-criteria-text description__job-criteria-text--criteria">Entry level</span></li>
        </ul>
    """.trimIndent()

    private val seeds: List<String> = listOf(
        profile,
        post,
        search,
        posting,
        resource("company_card_long.html"),
        resource("company_about_block.html")
    )

    private val interesting = charArrayOf('\u0000', '<', '>', '"', '\'', '&', '=', '/', '\\', '{', '}', '\n', '￿')

    private fun mutate(random: Random, input: String): String {
        var text = input
        repeat(1 + random.nextInt(4)) {
            if (text.isEmpty()) text = random.nextInt(0x80).toChar().toString()
            val at = random.nextInt(text.length)
            text = when (random.nextInt(10)) {
                // A character flipped, an interesting one, a random one.
                0 -> text.replaceRange(at, at + 1, (text[at].code xor (1 shl random.nextInt(7))).toChar().toString())
                1 -> text.replaceRange(at, at + 1, interesting[random.nextInt(interesting.size)].toString())
                2 -> text.replaceRange(at, at + 1, random.nextInt(0x80).toChar().toString())
                // Junk inserted.
                3 -> text.substring(0, at) + String(CharArray(1 + random.nextInt(8)) { random.nextInt(0x80).toChar() }) + text.substring(at)
                // A run removed.
                4 -> text.substring(0, at) + text.substring(minOf(text.length, at + 1 + random.nextInt(64)))
                // Cut short.
                5 -> text.substring(0, at)
                // Doubled.
                6 -> text + text.substring(at)
                // A run of one character: the quotes opened, the tags unclosed, the long attributes.
                7 -> text.substring(0, at) + interesting[random.nextInt(interesting.size)].toString().repeat(1 + random.nextInt(2_000)) + text.substring(at)
                // A piece of another page spliced in.
                8 -> {
                    val other = seeds[random.nextInt(seeds.size)]
                    val from = random.nextInt(other.length)
                    text.substring(0, at) + other.substring(from, minOf(other.length, from + 1 + random.nextInt(256)))
                }
                else -> text.substring(0, at) + text.substring(at, minOf(text.length, at + 1 + random.nextInt(32))).repeat(2 + random.nextInt(50)) + text.substring(at)
            }
        }
        return text
    }

    // HotSpot's per-thread allocation counter, by reflection: unit tests compile against android.jar, which has no
    // java.lang.management. -1 where the JVM has none (the time and throw checks still run).
    private val allocatedBytesOf: (() -> Long)? = runCatching {
        val bean = Class.forName("java.lang.management.ManagementFactory").getMethod("getThreadMXBean").invoke(null)
        val method = Class.forName("com.sun.management.ThreadMXBean").getMethod("getCurrentThreadAllocatedBytes")
        val read = { method.invoke(bean) as Long }
        read.takeIf { it() >= 0 }
    }.getOrNull()

    private fun allocatedBytes(): Long = allocatedBytesOf?.invoke() ?: -1

    // Every parse a server page goes through, each answering or giving null.
    private fun parseAll(input: String): List<Any?> = listOf(
        ProfilePageParser().parse(input, "someone-a1b2"),
        CompanyPageParser().parse(input, "chu-nantes"),
        PostPageParser().parse(input, "7508102288889098240"),
        JobsParser.parse_search_fragment(input),
        JobsParser.jobCount(input),
        JobsParser.parse_job_detail("4455683589", input)
    )

    @Test(timeout = 300_000)
    fun `seeded mutations of each page parse or give null, in bounded memory and time`() {
        // Each seed is valid as its own type.
        assertNotNull(ProfilePageParser().parse(profile, "someone-a1b2"))
        assertNotNull(PostPageParser().parse(post, "7508102288889098240")?.main)
        assertEquals(1, JobsParser.parse_search_fragment(search).size)
        assertNotNull(JobsParser.parse_job_detail("4455683589", posting))
        assertNotNull(CompanyPageParser().parse(seeds[4], "chu-nantes"))
        assertNotNull(CompanyPageParser().parse(seeds[5], "chu-nantes"))

        val random = Random(77)
        var slowest = 0L
        var slowestIteration = -1
        val started = System.nanoTime()
        repeat(PER_SEED * seeds.size) { i ->
            val input = mutate(random, seeds[i % seeds.size])
            val before = allocatedBytes()
            val t0 = System.nanoTime()
            try {
                parseAll(input)
            } catch (t: Throwable) {
                fail("iteration $i threw ${t::class.java.simpleName}: ${t.message} for ${input.take(200)}")
            }
            val took = System.nanoTime() - t0
            val allocated = if (before >= 0) allocatedBytes() - before else 0
            if (took > slowest) {
                slowest = took
                slowestIteration = i
            }
            // Six parses, each copying its input a few times at most: never an attacker-sized array.
            assertTrue("iteration $i allocated $allocated bytes for ${input.length}", allocated < 400L * input.length + 8_000_000)
            assertTrue("iteration $i took ${took / 1_000_000} ms for ${input.length} chars", took < TIME_BOUND_NANOS)
        }
        assertTrue("the allocation check must run on the test JVM", allocatedBytesOf != null)
        val seconds = (System.nanoTime() - started) / 1e9
        println("LinkedInParserFuzzTest: ${PER_SEED * seeds.size} inputs in %.2f s, slowest %.1f ms (iteration $slowestIteration)".format(seconds, slowest / 1e6))
    }

    @Test
    fun `random text of every short length gives null or a page`() {
        val random = Random(9)
        repeat(5_000) {
            val input = String(CharArray(random.nextInt(48)) { random.nextInt(0x80).toChar() })
            try {
                parseAll(input)
            } catch (t: Throwable) {
                fail("threw ${t::class.java.simpleName}: ${t.message} for $input")
            }
        }
        assertEquals(null, ProfilePageParser().parse("", "someone-a1b2"))
    }

    private companion object {
        const val PER_SEED = 5_000
        const val TIME_BOUND_NANOS = 2_000_000_000L
    }
}
