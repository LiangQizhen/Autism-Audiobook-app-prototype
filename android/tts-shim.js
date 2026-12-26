/* Gives the web prototype a speechSynthesis inside the Android app.
   Only runs in the APK (where window.AndroidTTS exists) and only if the WebView has no speechSynthesis. */
(function () {
  if (window.speechSynthesis || !window.AndroidTTS) return;
  var waiting = {}, n = 0;
  window.SpeechSynthesisUtterance = function (text) { this.text = text; this.rate = 1; this.volume = 1; this.lang = 'en-GB'; };
  window.__ttsEvent = function (id, type, charIndex) {
    var u = waiting[id]; if (!u) return;
    if (type === 'boundary' && u.onboundary) u.onboundary({ name: 'word', charIndex: charIndex });
    else if (type === 'start' && u.onstart) u.onstart({});
    else if (type === 'end' || type === 'error') {
      delete waiting[id];
      if (type === 'end' && u.onend) u.onend({});
      if (type === 'error' && u.onerror) u.onerror({});
    }
  };
  window.speechSynthesis = {
    speaking: false,
    speak: function (u) { var id = 'u' + (++n); waiting[id] = u; window.AndroidTTS.speak(String(u.text), u.rate || 1, u.volume == null ? 1 : u.volume, id); },
    cancel: function () { waiting = {}; window.AndroidTTS.cancel(); },
    pause: function () { window.AndroidTTS.cancel(); },
    resume: function () {},
    getVoices: function () { return []; }
  };
})();
