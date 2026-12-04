/* OmniVent shared behaviour.
   1. Confirmation dialog: add data-confirm="message" to any <form> that does something destructive.
   2. Success alerts close themselves after a few seconds.
   Note: this is only a convenience. Every rule is enforced again on the server. */
(function () {
  'use strict';

  document.addEventListener('DOMContentLoaded', function () {
    var modalEl = document.getElementById('ovConfirmModal');
    if (modalEl && window.bootstrap) {
      var modal = new bootstrap.Modal(modalEl);
      var messageEl = document.getElementById('ovConfirmMessage');
      var yesBtn = document.getElementById('ovConfirmYes');
      var pendingForm = null;

      document.addEventListener('submit', function (event) {
        var form = event.target;
        var message = form.getAttribute('data-confirm');
        if (!message) { return; }
        event.preventDefault();
        pendingForm = form;
        messageEl.textContent = message;
        modal.show();
      });

      yesBtn.addEventListener('click', function () {
        if (pendingForm) {
          // Calls the native submit so the data-confirm listener is not triggered again.
          HTMLFormElement.prototype.submit.call(pendingForm);
          pendingForm = null;
        }
      });
    }

    document.querySelectorAll('.alert[data-autohide]').forEach(function (el) {
      setTimeout(function () {
        if (window.bootstrap) { bootstrap.Alert.getOrCreateInstance(el).close(); }
      }, 5000);
    });
  });
})();
