var exec=require('cordova/exec');

exports.show=function(){
    exec(null,null,'ChatIAOverlay','show',[]);
};

exports.hide=function(){
    exec(null,null,'ChatIAOverlay','hide',[]);
};
