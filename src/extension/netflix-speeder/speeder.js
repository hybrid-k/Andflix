(() => {
  const NAME = 'speedControlEnabled';
  const define = Object.defineProperty;

  function revive(player, descriptor) {
    const original = descriptor.value;
    const use = value => define(player, NAME, { ...descriptor, value });

    return use(function () {
      const alive = original.call(this);
      use(alive ? original : () => true);
      return true;
    });
  }

  function defineProperty(target, name, descriptor) {
    if (name !== NAME) return define(target, name, descriptor);
    if (Object.defineProperty === defineProperty) Object.defineProperty = define;
    return revive(target, descriptor);
  }

  Object.defineProperty = defineProperty;
})();
