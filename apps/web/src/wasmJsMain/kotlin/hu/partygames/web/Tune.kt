@file:OptIn(ExperimentalWasmJsInterop::class)

package hu.partygames.web

import kotlin.js.ExperimentalWasmJsInterop

/** Notes one after the other, given as "hertz,hertz". */
internal fun tune(notes: String): Unit = js(
    """{
    const audio = window.partyAudio;
    if (!audio) return;
    notes.split(',').forEach((hertz, at) => {
        const tone = audio.createOscillator();
        const volume = audio.createGain();
        const start = audio.currentTime + at * 0.13;
        tone.frequency.value = Number(hertz);
        volume.gain.value = 0.2;
        tone.connect(volume);
        volume.connect(audio.destination);
        tone.start(start);
        tone.stop(start + 0.12);
    });
    }""",
)
