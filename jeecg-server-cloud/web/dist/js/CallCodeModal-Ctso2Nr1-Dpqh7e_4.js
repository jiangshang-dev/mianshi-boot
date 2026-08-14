import{d as P,G as $,y as b,A as h,z as f,B as S,H as D,u as k,Q as I,b as g,e as v,D as E}from"./vue-vendor-DFhZZw5k.js";import{E as _,u as F,b9 as N,bd as R,b7 as U,f as z}from"./index-DDqjmOOG.js";import{B as V}from"./index-D76Vzh6X.js";import{a as G}from"./useModal-DJQG4Ktg.js";import{T as H,O as K}from"./index-DCfMFbvP.js";import"./emoji-mart-vue-fast-rDYYzoh5.js";import"./BasicModal-DZzavtNm.js";import"./ModalHeader-s0_YbR3p.js";import"./useTimeout-DTX7zkMz.js";import"./index-DbPWFqrn.js";import"./useWindowSizeFn-BOJU8Djw.js";import"./index-M8rLZkpZ.js";import"./index-DeY5QLqe.js";import"./index-DiEn5uha.js";import"./index-gdYC6R6H.js";import"./useScrollTo-DYw-r1-s.js";import"./useIntersectionObserver-BFsex517.js";import"./useAppInject-Da7AoQUB.js";import"./index-WUFOltYG.js";import"./index-aEJKSZHI.js";import"./index-DPeDQxHw.js";import"./shallowequal-BdHArPTT.js";import"./_baseUniq-94ZUVc4R.js";import"./injectionKey-DGYNie3Z.js";import"./OverrideContext-CpJAJciS.js";import"./Dropdown-B0J5NH-t.js";import"./PlusOutlined-CVBnmdi7.js";var T=(C,A,n)=>new Promise((u,s)=>{var i=o=>{try{p(n.next(o))}catch(c){s(c)}},w=o=>{try{p(n.throw(o))}catch(c){s(c)}},p=o=>o.done?u(o.value):Promise.resolve(o.value).then(i,w);p((n=n.apply(C,A)).next())});const q={key:0,class:"call-code-modal-content"},J={style:{display:"flex","justify-content":"flex-end","margin-top":"8px"}},be=P({__name:"CallCodeModal",setup(C){const{createMessage:A}=_(),n=g("curl"),u=g(""),s=g(""),i=g(""),{domainUrl:w}=F(),[p,{closeModal:o,getOpen:c}]=G(a=>T(null,null,function*(){i.value="";const{record:e}=a;if(!e){i.value="[错误] 没有传入流程数据！";return}const l=z(),{id:t,metadata:r}=e;if(!r){i.value="[错误] 没有找到入参参数！";return}j(t,r,l),M(t,r)}));function j(a,e,l){let t='"inputParams": {';const r="      ",d=[];if(Array.isArray(e)&&e.length>0)for(const{field:y}of e)B(y)||d.push(`${r}  "${y}": ""`);d.length>0?(t+=`
`,t+=d.join(`,
`),t+=`
`,t+=r+"},"):t+="},",u.value=`
curl --request POST \\
  --url ${w}/airag/flow/run \\
  --header 'Accept: */*' \\
  --header 'Accept-Encoding: gzip, deflate, br' \\
  --header 'Connection: keep-alive' \\
  --header 'Content-Type: application/json' \\
  --header 'Cookie: JSESSIONID=442C48D3D1D0B2878A597AB6EBF2A07E' \\
  --header 'User-Agent: PostmanRuntime-ApipostRuntime/1.1.0' \\
  --header 'X-Access-Token: ${l}' \\
  --data '{
      "flowId": "${a}",
      ${t}
      "responseMode":"blocking"
    }'
    `.trim()}function M(a,e){const l=[];if(Array.isArray(e)&&e.length>0)for(const{field:t}of e)B(t)||l.push(`inputs.put("${t}", "");`);s.value=`
@Autowired
ISysBaseAPI sysBaseAPI;
// ..... 省略代码
AiragFlowDTO params = new AiragFlowDTO();
params.setFlowId("${a}");
Map<String, Object> inputs = new HashMap<>();
${l.join(`
`)}
params.setInputParams(inputs);
Result<Object> o = (Result<Object>) sysBaseAPI.runAiragFlow(params);
`.trim()}function B(a){return["history"].includes(a)}function x(){return T(this,null,function*(){const a=n.value==="curl"?u.value:s.value;U(a)?A.success("复制成功"):prompt("复制失败，请手动复制",a)})}function O(){o()}return(a,e)=>{const l=N,t=R,r=K,d=H,y=$("a-button");return h(),b(k(V),{onRegister:k(p),width:"600px",header:null,footer:null,canFullscreen:!1,wrapClassName:"call-code-modal",onOk:x,onClose:O},{default:f(()=>[k(c)?(h(),S("div",q,[e[4]||(e[4]=I("p",{class:"call-code-modal-title"},"查看调用代码",-1)),i.value?(h(),b(l,{key:0,description:i.value},null,8,["description"])):(h(),b(d,{key:1,activeKey:n.value,"onUpdate:activeKey":e[2]||(e[2]=m=>n.value=m),animated:""},{default:f(()=>[v(r,{key:"curl",tab:"curl"},{default:f(()=>[v(t,{value:u.value,"onUpdate:value":e[0]||(e[0]=m=>u.value=m),rows:20,style:{resize:"none"}},null,8,["value"])]),_:1}),v(r,{key:"java",tab:"java"},{default:f(()=>[v(t,{value:s.value,"onUpdate:value":e[1]||(e[1]=m=>s.value=m),rows:20,style:{resize:"none"}},null,8,["value"])]),_:1})]),_:1},8,["activeKey"])),I("div",J,[v(y,{type:"primary",preIcon:"ant-design:copy-outlined",onClick:x},{default:f(()=>[...e[3]||(e[3]=[E("复制",-1)])]),_:1})])])):D("",!0)]),_:1},8,["onRegister"])}}});export{be as default};
