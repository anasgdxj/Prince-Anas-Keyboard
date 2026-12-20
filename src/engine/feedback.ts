let audioContext: AudioContext | null = null;

export function triggerKeyFeedback(soundEnabled: boolean, vibrationEnabled: boolean): void {
  if (vibrationEnabled && typeof navigator !== 'undefined' && typeof navigator.vibrate === 'function') {
    try {
      navigator.vibrate(10);
    } catch {
      // Vibration API not allowed or unavailable.
    }
  }

  if (soundEnabled && typeof window !== 'undefined') {
    try {
      const AudioCtor = window.AudioContext || (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
      if (!AudioCtor) return;
      if (!audioContext) {
        audioContext = new AudioCtor();
      }
      if (audioContext.state === 'suspended') {
        void audioContext.resume();
      }
      const now = audioContext.currentTime;
      const oscillator = audioContext.createOscillator();
      const gain = audioContext.createGain();
      oscillator.type = 'triangle';
      oscillator.frequency.setValueAtTime(520, now);
      oscillator.frequency.exponentialRampToValueAtTime(180, now + 0.032);
      gain.gain.setValueAtTime(0.06, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.035);
      oscillator.connect(gain);
      gain.connect(audioContext.destination);
      oscillator.start(now);
      oscillator.stop(now + 0.038);
    } catch {
      // Ignore audio autoplay or synthesis restrictions.
    }
  }
}
