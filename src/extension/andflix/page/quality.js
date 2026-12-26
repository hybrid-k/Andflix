// Netflix's player starts with a poor picture until it knows how fast the connection is. This lets it start with the best one.
const BITRATE = 6000;

document.addEventListener('readystatechange', () => {
  const settings = window.netflix?.reactContext?.models?.playerModel?.data?.config?.core?.initParams;
  if (settings) settings.minInitVideoBitrate = BITRATE;
}, { once: true });
