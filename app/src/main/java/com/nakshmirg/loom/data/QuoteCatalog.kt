package com.nakshmirg.loom.data

import java.util.Calendar

/**
 * Curated offline minimalist daily quotes (0 KB network overhead).
 */
object QuoteCatalog {
    private val quotes = listOf(
        "Simplicity is the ultimate sophistication." to "Leonardo da Vinci",
        "Less, but better." to "Dieter Rams",
        "Small daily improvements lead to stunning results." to "Robin Sharma",
        "Focus is saying no to a hundred good ideas." to "Steve Jobs",
        "Well begun is half done." to "Aristotle",
        "Clarity precedes mastery." to "Robin Sharma",
        "Make it simple, but significant." to "Don Draper",
        "Order is the shape upon which beauty depends." to "Pearl S. Buck",
        "Action is the foundational key to all success." to "Pablo Picasso",
        "Stay hungry, stay foolish." to "Stewart Brand",
        "Do less with greater presence." to "Loom",
        "Calm mind, sharp craft." to "Loom",
        "Build things that feel effortless." to "Loom",
        "Direction matters more than speed." to "Loom",
        "Quiet consistency beats loud intensity." to "Loom",
        "Design is intelligence made visible." to "Alina Wheeler",
        "Perfection is achieved when nothing is left to take away." to "Antoine de Saint-Exupéry",
        "Begin anywhere." to "John Cage",
        "Create what you wish existed." to "Loom",
        "Attention is your rarest resource." to "Loom",
        "Leave room to breathe." to "Loom",
        "Discipline equals freedom." to "Jocko Willink",
        "Progress over perfection." to "Loom",
        "Keep the main thing the main thing." to "Stephen Covey",
        "Stillness is where insight lives." to "Loom",
        "Measure twice, ship once." to "Loom",
        "Energy flows where focus goes." to "Tony Robbins",
        "A clear desk is a clear mind." to "Loom",
        "Craftsmanship is care made durable." to "Loom",
        "Every day is a fresh canvas." to "Loom"
    )

    fun quoteForToday(): Pair<String, String> {
        val cal = Calendar.getInstance()
        val day = cal.get(Calendar.DAY_OF_YEAR) + cal.get(Calendar.YEAR) * 366
        val idx = kotlin.math.abs(day) % quotes.size
        return quotes[idx]
    }
}
