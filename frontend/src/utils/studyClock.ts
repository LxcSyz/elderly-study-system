/** Visible playback or reading within the idle timeout counts as effective study time. */
export function createStudyClock(now = () => performance.now(), idleMs = 60000) {
  let last = now()
  let elapsed = 0
  let visible = false
  let playing = false
  let readingUntil = last
  const tick = () => {
    const end = now()
    if (visible) elapsed += Math.max(0, (playing ? end : Math.min(end, readingUntil)) - last)
    last = end
  }
  return {
    setVisible(value: boolean) { tick(); visible = value },
    setPlaying(value: boolean) { tick(); playing = value },
    read() { tick(); readingUntil = now() + idleMs },
    minutes() { tick(); return Math.floor(elapsed / 60000) }
  }
}
