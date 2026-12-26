if (window === top && !isWaiting) {
  const observer = new PerformanceObserver(list => {
    if (list.getEntriesByName('first-contentful-paint').length) tellApp({ ready: true });
  });
  observer.observe({ type: 'paint', buffered: true });
}
