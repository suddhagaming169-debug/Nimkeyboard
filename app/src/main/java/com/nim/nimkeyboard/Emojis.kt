package com.nim.nimkeyboard

object Emojis {
    private const val RAW =
        "😀 😃 😄 😁 😆 😅 😂 🤣 🙂 🙃 😉 😊 😇 🥰 😍 🤩 😘 😗 😚 😋 😛 😜 🤪 😝 " +
        "🤑 🤗 🤭 🤔 🤐 😐 😑 😶 😏 😒 🙄 😬 😌 😔 😪 😴 😷 🤒 🤕 🤢 🥵 🥶 😵 🤯 " +
        "🤠 😎 🤓 🧐 😕 😟 🙁 😮 😲 😳 🥺 😦 😨 😰 😥 😢 😭 😱 😖 😣 😞 😓 😩 😫 " +
        "🥱 😤 😡 😠 🤬 😈 💀 💩 🤡 👻 👽 🤖 " +
        "❤️ 🧡 💛 💚 💙 💜 🖤 🤍 💔 💕 💞 💓 💗 💖 💘 💝 " +
        "👍 👎 👌 ✌️ 🤞 🤟 🤘 🤙 👈 👉 👆 👇 ☝️ ✋ 🤚 🖖 👋 🤝 🙏 💪 👏 🙌 🤲 " +
        "🔥 ✨ ⭐ 🌟 💫 🎉 🎊 🎈 🎁 🏆 ☀️ 🌙 🌈 ☔ ❄️ 🌸 🌹 🌺 🍀 🍎 🍌 🍕 🍔 " +
        "🍟 🍰 ☕ 🍺 ⚽ 🏏 🎵 🎶 📱 💻 📷 🚗 ✈️ 🏠 💯 ✅ ❌ ❓ ❗ 💰 🎂"

    val LIST: List<String> = RAW.split(" ").filter { it.isNotEmpty() }
}
