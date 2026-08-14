import{d as C,b as u,G as n,y as R,z as e,A as b,e as a,D as r}from"./vue-vendor-DFhZZw5k.js";import{C as B}from"./index-CmoYVZUN.js";import{P as j}from"./index-ChMC7i7g.js";import"./index-BCXmv6Wf.js";import{R as c}from"./Group-BxAK9vH3.js";import{b6 as f,M as y,aB as D}from"./index-DDqjmOOG.js";import"./useWindowSizeFn-BOJU8Djw.js";import"./emoji-mart-vue-fast-rDYYzoh5.js";import"./htmlmixed-BLfH-CsE.js";/* empty css             */import"./useMenuSetting-C8AFhTQ_.js";import"./useFullContent-qcTy7p4u.js";import"./useContentHeight-BuRWk1rc.js";import"./onMountedOrActivated-BwnVJuI4.js";import"./useContentViewHeight-BwL1Hkx0.js";import"./usePageContext-MXNUlgk7.js";import"./injectionKey-DPVn4AgL.js";import"./ArrowLeftOutlined-BjP97-E9.js";import"./ArrowRightOutlined-KQbB_ADc.js";import"./index-BQEyFY9D.js";import"./dropdown-CQWLdT5U.js";import"./Dropdown-B0J5NH-t.js";import"./OverrideContext-CpJAJciS.js";import"./index-DPeDQxHw.js";import"./shallowequal-BdHArPTT.js";import"./_baseUniq-94ZUVc4R.js";import"./injectionKey-DGYNie3Z.js";import"./index-D9_nzSQu.js";import"./eagerComputed-BCbZO9MS.js";import"./transButton-D93-uuNS.js";import"./operationUnit-vCu2co3e.js";import"./RadioButton-BDE3KOOR.js";import"./Checkbox-8aN8UTdU.js";const v='{"name":"BeJson","url":"http://www.xxx.com","page":88,"isNonProfit":true,"address":{"street":"科技园路.","city":"江苏苏州","country":"中国"},"links":[{"name":"Google","url":"http://www.xxx.com"},{"name":"Baidu","url":"http://www.xxx.com"},{"name":"SoSo","url":"http://www.xxx.com"}]}',k=`
      (() => {
        var htmlRoot = document.getElementById('htmlRoot');
        var theme = window.localStorage.getItem('__APP__DARK__MODE__');
        if (htmlRoot && theme) {
          htmlRoot.setAttribute('data-theme', theme);
          theme = htmlRoot = null;
        }
      })();
  `,P=`
     <!DOCTYPE html>
<html lang="en" id="htmlRoot">
  <head>
    <meta charset="UTF-8" />
    <meta http-equiv="X-UA-Compatible" content="IE=edge,chrome=1" />
    <meta name="renderer" content="webkit" />
    <meta
      name="viewport"
      content="width=device-width,initial-scale=1.0,minimum-scale=1.0,maximum-scale=1.0,user-scalable=0"
    />
    <title><%= title %></title>
    <link rel="icon" href="/favicon.ico" />
  </head>
  <body>
    <div id="app">
    </div>
  </body>
</html>
  `,E=C({components:{CodeEditor:B,PageWrapper:j,RadioButton:c.Button,RadioGroup:c.Group,ASpace:f},setup(){const o=u("application/json"),t=u(v);function p(s){const i=s.target.value;if(i==="application/json"){t.value=v;return}if(i==="htmlmixed"){t.value=P;return}if(i==="javascript"){t.value=k;return}}function d(){y.info({title:"编辑器当前值",content:t.value})}return{value:t,modeValue:o,handleModeChange:p,showData:d}}});function A(o,t,p,d,s,i){const h=n("a-button"),m=n("RadioButton"),w=n("RadioGroup"),g=f,_=n("CodeEditor"),x=n("PageWrapper");return b(),R(x,{title:"代码编辑器组件示例",contentFullHeight:"",fixedHeight:"",contentBackground:""},{extra:e(()=>[a(g,{size:"middle"},{default:e(()=>[a(h,{onClick:o.showData,type:"primary"},{default:e(()=>[...t[2]||(t[2]=[r("获取数据",-1)])]),_:1},8,["onClick"]),a(w,{"button-style":"solid",value:o.modeValue,"onUpdate:value":t[0]||(t[0]=l=>o.modeValue=l),onChange:o.handleModeChange},{default:e(()=>[a(m,{value:"application/json"},{default:e(()=>[...t[3]||(t[3]=[r(" json数据 ",-1)])]),_:1}),a(m,{value:"htmlmixed"},{default:e(()=>[...t[4]||(t[4]=[r(" html代码 ",-1)])]),_:1}),a(m,{value:"javascript"},{default:e(()=>[...t[5]||(t[5]=[r(" javascript代码 ",-1)])]),_:1})]),_:1},8,["value","onChange"])]),_:1})]),default:e(()=>[a(_,{value:o.value,"onUpdate:value":t[1]||(t[1]=l=>o.value=l),mode:o.modeValue},null,8,["value","mode"])]),_:1})}const st=D(E,[["render",A],["__file","/Users/xiaobai/Deveploer/workspace/company/lingxi/JeecgBoot/jeecgboot-vue3/src/views/demo/editor/json/index.vue"]]);export{st as default};
