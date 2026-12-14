var exec = require("cordova/exec");

exports.show = function(success, error) {
    exec(success, error, "ChatIAOverlay", "show", []);
};

exports.hide = function(success, error) {
    exec(success, error, "ChatIAOverlay", "hide", []);
};
