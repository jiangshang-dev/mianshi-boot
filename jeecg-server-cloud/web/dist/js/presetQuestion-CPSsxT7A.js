var D=Object.defineProperty,E=Object.defineProperties;var M=Object.getOwnPropertyDescriptors;var B=Object.getOwnPropertySymbols;var W=Object.prototype.hasOwnProperty,q=Object.prototype.propertyIsEnumerable;var x=(s,e,t)=>e in s?D(s,e,{enumerable:!0,configurable:!0,writable:!0,value:t}):s[e]=t,k=(s,e)=>{for(var t in e||(e={}))W.call(e,t)&&x(s,t,e[t]);if(B)for(var t of B(e))q.call(e,t)&&x(s,t,e[t]);return s},S=(s,e)=>E(s,M(e));import{d as Q,b as a,f as j,o as I,x as $,G as F,B as m,H as b,Q as d,F as N,C as O,A as p,y as R,E as T}from"./vue-vendor-DFhZZw5k.js";import{aB as U}from"./index-DDqjmOOG.js";import"./emoji-mart-vue-fast-rDYYzoh5.js";const V=Q({name:"presetQuestion"}),A=Q(S(k({},V),{props:{quickCommandData:{type:Object}},emits:["outQuestion"],setup(s,{expose:e,emit:t}){e();const r=t,c=s,C=a(c.quickCommandData),i=a(""),n=a(""),h=a(""),l=a(null),_=a(!1);let f=null;const v=o=>{clearTimeout(f),f=setTimeout(()=>{const u=o.target.scrollLeft,g=o.target.offsetWidth,w=o.target.scrollWidth;w>g?_.value=!0:_.value=!1,u<=0?i.value="disabled":w-g==u?n.value="disabled":(i.value="",n.value="")},100)},y=o=>{const u=l.value.offsetWidth;o=="prev"?l.value.scrollLeft=l.value.scrollLeft-u:o=="next"&&(l.value.scrollLeft=l.value.scrollLeft+u)},z=o=>{r("outQuestion",o)};j(()=>c.quickCommandData,o=>{C.value=c.quickCommandData}),I(()=>{l.value.addEventListener("scroll",v,!1),v({target:l.value})}),$(()=>{l.value.removeEventListener("scroll",v)});const L={emit:r,props:c,data:C,leftBtnStatus:i,rightBtnStatus:n,rightBtn:h,ulElemRef:l,btnShow:_,get timer(){return f},set timer(o){f=o},handleScroll:v,onScroll:y,handleQuestion:z};return Object.defineProperty(L,"__isScriptSetup",{enumerable:!1,value:!0}),L}})),G={class:"presetQuestion-wrap"},H={class:"content"},J={ref:"ulElemRef"},P=["onClick"],K={class:"question-descr"},X={key:1,width:"14px",height:"14px",viewBox:"0 0 24 24",fill:"currentColor",xmlns:"http://www.w3.org/2000/svg"};function Y(s,e,t,r,c,C){const i=F("Icon");return p(),m("div",G,[b(`    <svg
      v-if="btnShow"
      class="leftBtn"
      :class="leftBtnStatus"
      t="1710296339017"
      viewBox="0 0 1024 1024"
      version="1.1"
      xmlns="http://www.w3.org/2000/svg"
      p-id="5070"
      @click="onScroll('prev')"
    >
      <path
        d="M970.496 543.829333l30.165333-30.165333-415.829333-415.914667a42.837333 42.837333 0 0 0-60.288 0 42.538667 42.538667 0 0 0 0 60.330667l355.413333 355.498667-355.413333 355.285333a42.496 42.496 0 0 0 0 60.288c16.64 16.64 43.861333 16.469333 60.288 0.042667l383.914667-383.701334 1.749333-1.664z"
        fill="currentColor"
        p-id="5071"
      ></path>
    </svg>`),d("div",H,[d("ul",J,[(p(!0),m(N,null,O(r.data,(n,h)=>(p(),m("li",{key:h,class:"item",onClick:l=>r.handleQuestion(n.descr)},[d("div",K,[n.icon?(p(),R(i,{key:0,icon:n.icon,size:"20"},null,8,["icon"])):(p(),m("svg",X,[...e[0]||(e[0]=[d("path",{d:"M18.9839 1.85931C19.1612 1.38023 19.8388 1.38023 20.0161 1.85931L20.5021 3.17278C20.5578 3.3234 20.6766 3.44216 20.8272 3.49789L22.1407 3.98392C22.6198 4.1612 22.6198 4.8388 22.1407 5.01608L20.8272 5.50211C20.6766 5.55784 20.5578 5.6766 20.5021 5.82722L20.0161 7.14069C19.8388 7.61977 19.1612 7.61977 18.9839 7.14069L18.4979 5.82722C18.4422 5.6766 18.3234 5.55784 18.1728 5.50211L16.8593 5.01608C16.3802 4.8388 16.3802 4.1612 16.8593 3.98392L18.1728 3.49789C18.3234 3.44216 18.4422 3.3234 18.4979 3.17278L18.9839 1.85931zM13.5482 4.07793C13.0164 2.64069 10.9836 2.64069 10.4518 4.07793L8.99368 8.01834C8.82648 8.47021 8.47021 8.82648 8.01834 8.99368L4.07793 10.4518C2.64069 10.9836 2.64069 13.0164 4.07793 13.5482L8.01834 15.0063C8.47021 15.1735 8.82648 15.5298 8.99368 15.9817L10.4518 19.9221C10.9836 21.3593 13.0164 21.3593 13.5482 19.9221L15.0063 15.9817C15.1735 15.5298 15.5298 15.1735 15.9817 15.0063L19.9221 13.5482C21.3593 13.0164 21.3593 10.9836 19.9221 10.4518L15.9817 8.99368C15.5298 8.82648 15.1735 8.47021 15.0063 8.01834L13.5482 4.07793zM5.01608 16.8593C4.8388 16.3802 4.1612 16.3802 3.98392 16.8593L3.49789 18.1728C3.44216 18.3234 3.3234 18.4422 3.17278 18.4979L1.85931 18.9839C1.38023 19.1612 1.38023 19.8388 1.85931 20.0161L3.17278 20.5021C3.3234 20.5578 3.44216 20.6766 3.49789 20.8272L3.98392 22.1407C4.1612 22.6198 4.8388 22.6198 5.01608 22.1407L5.50211 20.8272C5.55784 20.6766 5.6766 20.5578 5.82722 20.5021L7.14069 20.0161C7.61977 19.8388 7.61977 19.1612 7.14069 18.9839L5.82722 18.4979C5.6766 18.4422 5.55784 18.3234 5.50211 18.1728L5.01608 16.8593z"},null,-1)])])),d("span",null,T(n.name),1)])],8,P))),128))],512)]),b(`    <svg
      v-if="btnShow"
      class="rightBtn"
      :class="rightBtnStatus"
      t="1710296339017"
      viewBox="0 0 1024 1024"
      version="1.1"
      xmlns="http://www.w3.org/2000/svg"
      p-id="5070"
      @click="onScroll('next')"
    >
      <path
        d="M970.496 543.829333l30.165333-30.165333-415.829333-415.914667a42.837333 42.837333 0 0 0-60.288 0 42.538667 42.538667 0 0 0 0 60.330667l355.413333 355.498667-355.413333 355.285333a42.496 42.496 0 0 0 0 60.288c16.64 16.64 43.861333 16.469333 60.288 0.042667l383.914667-383.701334 1.749333-1.664z"
        fill="currentColor"
        p-id="5071"
      ></path>
    </svg>`)])}const o1=U(A,[["render",Y],["__scopeId","data-v-91c21f61"],["__file","/Users/xiaobai/Deveploer/workspace/company/lingxi/JeecgBoot/jeecgboot-vue3/src/views/super/airag/aiapp/chat/presetQuestion.vue"]]);export{o1 as default};
