var C=(e,t,m)=>new Promise((y,g)=>{var a=i=>{try{p(m.next(i))}catch(d){g(d)}},r=i=>{try{p(m.throw(i))}catch(d){g(d)}},p=i=>i.done?y(i.value):Promise.resolve(i.value).then(a,r);p((m=m.apply(e,t)).next())});import{d as q,b as h,r as j,G as v,y as w,z as o,A as k,e as n,H as S,Q as b,D as E}from"./vue-vendor-DFhZZw5k.js";import{B as Q}from"./index-D76Vzh6X.js";import{a as W}from"./index-BPq4gjyI.js";import{u as z}from"./useOnlineTest-BQYgUkfv.js";import{E as L,u as X}from"./EnhanceJsHistory-BwJYCbMz.js";import{e as Y,f as Z}from"./enhance.api-bCGVF3cZ.js";import{T as ee,dJ as te,E as se,aB as oe,b6 as ae}from"./index-DDqjmOOG.js";import{a as ie,u as le}from"./useModal-DJQG4Ktg.js";import{T as ne,O as re}from"./index-DCfMFbvP.js";import"./BasicModal-DZzavtNm.js";import"./ModalHeader-s0_YbR3p.js";import"./useTimeout-DTX7zkMz.js";import"./emoji-mart-vue-fast-rDYYzoh5.js";import"./index-DbPWFqrn.js";import"./useWindowSizeFn-BOJU8Djw.js";import"./index-M8rLZkpZ.js";import"./index-DeY5QLqe.js";import"./index-DiEn5uha.js";import"./index-gdYC6R6H.js";import"./useScrollTo-DYw-r1-s.js";import"./useIntersectionObserver-BFsex517.js";import"./useAppInject-Da7AoQUB.js";import"./index-WUFOltYG.js";import"./index-aEJKSZHI.js";import"./helper-DHBjnQRU.js";import"./BasicForm.vue_vue_type_style_index_0_lang-DyZnMAkR.js";import"./breakpointEnum-BhAg6bcX.js";import"./index-CpjpoQe2.js";import"./eagerComputed-BCbZO9MS.js";import"./index-DTPwcN2m.js";import"./injectionKey-DGYNie3Z.js";import"./isNumeric-DjvBa-1E.js";import"./index-CSJB1daX.js";import"./index-DPeDQxHw.js";import"./shallowequal-BdHArPTT.js";import"./_baseUniq-94ZUVc4R.js";import"./OverrideContext-CpJAJciS.js";import"./Dropdown-B0J5NH-t.js";import"./PlusOutlined-CVBnmdi7.js";const F={list:[{text:".acceptHrefParams",displayText:"acceptHrefParams",superiors:"this",desc:"获取地址栏上的条件"},{text:".currentPage",displayText:"currentPage",superiors:"this",desc:"获取当前页数，默认1"},{text:".currentTableName",displayText:"currentTableName",desc:"获取当前表名"},{text:".description",displayText:"description",superiors:"this",desc:"获取当前表描述"},{text:".hasChildrenField",displayText:"hasChildrenField",superiors:"this",desc:"如果是树形列表，获取是否有子节点字段名"},{text:".ID",displayText:"ID",superiors:"this",desc:"获取当前表的配置ID"},{text:".pageSize",displayText:"pageSize",superiors:"this",desc:"获取当前每页条数，默认10"},{text:".queryParam",displayText:"queryParam",superiors:"this",desc:"获取查询表单的查询条件"},{text:".selectedRowKeys",displayText:"selectedRowKeys",superiors:"this",desc:"获取选中行的id的数组"},{text:".selectedRows",displayText:"selectedRows",superiors:"this",desc:"获取选中行的数据数组"},{text:".sortField",displayText:"sortField",superiors:"this",desc:"获取排序字段，默认‘id’"},{text:".sortType",displayText:"sortType",superiors:"this",desc:"获取排序类型，默认升序‘asc’"},{text:".total",displayText:"total",superiors:"this",desc:"获取总条数"},{text:".loading",displayText:"loading",superiors:"this",desc:"设置/获取loading"},{text:".loadData()",displayText:"loadData()",superiors:"this",desc:"加载数据"},{text:".clearSelectedRow()",displayText:"clearSelectedRow()",superiors:"this",desc:"清除选中的行"},{text:".getLoadDataParams()",displayText:"getLoadDataParams()",superiors:"this",desc:"获取所有的查询条件，返回一个对象，包括：查询表单，高级查询，地址栏参数，分页信息，排序信息等"},{text:".isTree()",displayText:"isTree()",superiors:"this",desc:"判断当前表是不是树，返回布尔值"},{text:`beforeEdit(row){
  return new Promise((resolve, reject) => {
    if(row.字段名 == '字段值'){
      reject('测试~');
    }else{
      resolve();
    }
  })     
}`,displayText:"beforeEdit(row){}",desc:"点击操作列下的编辑按钮触发，返回promise对象"},{text:`beforeDelete(row){
	return new Promise((resolve, reject) => {
  	if(row.字段名 == '字段值'){
    	reject('测试~');
    }else{
    	resolve();
    }
  })     
}`,displayText:"beforeDelete(row){}",desc:"点击操作列下的删除按钮触发，返回promise对象"},{text:"console.log()",displayText:"console.log()",desc:"打印日志"}],form:[{text:".loading",displayText:"loading",superiors:"this",desc:"是否加载中，返回的是一个ref对象"},{text:".isUpdate",displayText:"isUpdate",superiors:"this",desc:"是否是编辑页面，返回的是一个ref对象"},{text:".onlineFormRef",displayText:"onlineFormRef",superiors:"this",desc:"主表/单表表单的ref对象"},{text:".refMap",displayText:"refMap",superiors:"this",desc:"子表表单/子表table的ref对象map，key为子表表名"},{text:".subActiveKey",displayText:"subActiveKey",superiors:"this",desc:"子表的激活的tab索引值对应的字符串，从‘0’开始，返回的是一个ref对象"},{text:".sh",displayText:"sh",superiors:"this",desc:"单表/主表字段的显示隐藏状态"},{text:".submitFlowFlag",displayText:"submitFlowFlag",superiors:"this",desc:"是否提交表单后自动提交流程，返回一个ref对象"},{text:".subFormHeight",displayText:"subFormHeight",superiors:"this",desc:"一对一子表表单的高度，不需要设置，返回一个ref对象"},{text:".subTableHeight",displayText:"subTableHeight",superiors:"this",desc:"一对多子表table的高度，不需要设置，返回一个ref对象"},{text:".tableName",displayText:"tableName",superiors:"this",desc:"当前表名，返回的是一个ref对象"},{text:".$nextTick",displayText:"$nextTick",superiors:"this",desc:"调用的是vue3的nextTick"},{text:".字段名_load",displayText:"字段名_load",superiors:"this",desc:"控制字段的加载与否，设置为false表示当前字段不加载"},{text:".字段名_disabled",displayText:"字段名_disabled",superiors:"this",desc:"控制字段的禁用与否，设置为true表示当前字段禁用"},{text:".addSubRows(tableName, rows)",displayText:"addSubRows(tableName, rows)",superiors:"this",desc:"往一对多子表table里添加数据"},{text:".changeOptions(field, options)",texdisplayTextt:"changeOptions(field, options)",superiors:"this",desc:"改变单表/主笔 下拉控件的下拉选项"},{text:".clearSubRows(tableName)",displayText:"clearSubRows(tableName)",superiors:"this",desc:"清空一对多子表table的数据"},{text:".clearThenAddRows(tableName, rows)",displayText:"clearThenAddRows(tableName, rows)",superiors:"this",desc:"先清空一对多子表table的数据，再往里添加数据"},{text:".getFieldsValue()",displayText:"getFieldsValue()",superiors:"this",desc:"获取主表/单表 所有字段的值"},{text:".getSubTableInstance(tableName)",displayText:"getSubTableInstance(tableName)",superiors:"this",desc:"获取子表的实例对象，这个对象可以调用子表table的方法"},{text:".setFieldsValue(row)",displayText:"setFieldsValue(row)",superiors:"this",desc:"设置主表/单表 字段的值"},{text:".triggleChangeValues(values,id,target)",displayText:"triggleChangeValues(values,id,target)",superiors:"this",desc:"改变单表/主表/子表 字段的值，一般用于change事件，其中id，target需要通过change事件的内置参数获取，如果不传id，target的值，则改变的是主表的字段"},{text:".triggleChangeValue(field, value)",displayText:"triggleChangeValue(field, value)",superiors:"this",desc:"设置单表/主表 字段的值"},{text:".onlineFormValueChange(field, value, otherValus)",displayText:"onlineFormValueChange(field, value, otherValus)",superiors:"this",desc:"定义后，当表单值改变的时候会触发该方法（因js增强hook方式不支持原来的onlChange，所以定义此方法）"},{text:".changeSubTableOptions(tableName，field，options)",displayText:"changeSubTableOptions(tableName，field，options)",superiors:"this",desc:"改变一对一子表下拉框options"},{text:".changeSubFormbleOptions(tableName，field，options)",displayText:"changeSubFormbleOptions(tableName，field，options)",superiors:"this",desc:"改变一对多子表下拉框options"},{text:".changeRemoteOptions({ field, dict, label, type?, subTableName? })",displayText:"changeRemoteOptions({ field, dict, label, type?, subTableName? })",superiors:"this",desc:"改变动态下拉框options"},{text:".submitFormAndFlow()",displayText:"submitFormAndFlow()",superiors:"this",desc:"表单提交且发起流程"},{text:`beforeSubmit(row){
	return new Promise((resolve, reject)=>{
    //此处模拟等待时间，可能需要发起请求
    setTimeout(()=>{
      if(row.字段名 == '字段值'){
        // 当某个字段不满足要求的时候可以reject 
        reject('测试~');
      }else{
        resolve();
      }
    },3000)
  })
}`,displayText:"beforeSubmit(row){}",desc:"提交前置事件"},{text:`loaded(){
  this.$nextTick(()=>{
    // let text = '测试js增强设置默认值';
    // if(this.isUpdate.value === true){
    //   text = '测试js增强修改表单值';
    // }
    this.setFieldsValue({
      字段名: 修改的值
    })
  })
}`,displayText:"loaded(){}",desc:"表单加载事件"},{text:`onlChange(){
  return {
    字段名(){
      let value = event.value
      console.log(value)
      this.triggleChangeValues({'字段名': '修改后的值'})
    }
  }
 }`,displayText:"onlChange(){}",desc:"单表#表单值改变事件"},{text:`子表名_onlChange(){
  return {
    字段名(){
      let value = event.value;
      console.log(value);
      let row = {'字段名': '测试一对多值改变：'+value};
      this.triggleChangeValues(row, event.row.id, event.target)
  }
  }
}`,displayText:"子表名_onlChange(){}",desc:"子表#表单值改变事件"},{text:`子表名_onlChange(){
  return {
    子表字段01(){
      this.getSubTableInstance('子表名').getValues((err,values)=>{
        this.triggleChangeValues({'主表字段名': '修改后的值'})
      }) 
    },
  }
}
`,displayText:"子表名_onlChange(){}",desc:"子改主#表单值改变事件"},{text:`onlChange(){
  return {
    字段名01(){
      let value = event.value
      this.changeOptions('字段名02', '修改后的值');
    }
    字段名02(){
      let value = event.value
      this.changeOptions('字段名03', '修改后的值');
    }
  }
}`,displayText:"changeOptions()",desc:"js增强实现下拉联动"},{text:"console.log()",displayText:"console.log()",desc:"打印日志"}],common:[{text:`getAction('请求url', { 'key': 'value'}).then(res => {
  console.log(res)
})`,displayText:"getAction(url, param)",desc:"get请求"},{text:`postAction('请求url', { 'key': 'value'}).then(res => {
  console.log(res)
})`,displayText:"postAction(url, param)",desc:"post请求"},{text:`putAction('请求url', { 'key': 'value'}).then(res => {
  console.log(res)
})`,displayText:"putAction(url, param)",desc:"put请求"},{text:`deleteAction('请求url', { 'key': 'value'}).then(res => {
  console.log(res)
})`,displayText:"deleteAction(url, param)",desc:"delete请求"},{text:"this",displayText:"this",desc:"上下文"},{text:".openCustomModal({title,width,row,formComponent,requestUrl,hide,show})",displayText:"openCustomModal({title,width,row,formComponent,requestUrl,hide,show})",desc:"打开一个弹窗-参考 Js增强打开自定义弹窗"}]},de=q({name:"EnhanceJs",components:{BasicModal:Q,JCodeEditor:W,EnhanceJsHistory:L,QuestionCircleOutlined:te,Tooltip:ee},emits:["register"],setup(){const{createMessage:e}=se(),t=X(),m=h(),y=h(),g=j({form:{},list:{}}),a=h("list"),r=h(""),p=h(!1),i=h(!1),d=h(""),f=j({form:"",list:""}),c={form:!1,list:!1},x=h(!1),J=[...F.list,...F.common],N=[...F.form,...F.common],u=h("240px"),[O,{closeModal:A}]=ie(s=>C(null,null,function*(){$(s.row)})),[D,B]=le(),{aiTestMode:P,genEnhanceJsData:R}=z();function $(s){r.value=s.id,i.value=!1,d.value=s.tableName;let l=t.getEnhanceJs(r.value);(l==null?void 0:l.length)>0?(a.value=l[l.length-1].type,p.value=!0):p.value=!1,c.form=!1,c.list=!1,a.value?V(a.value):V("form"),x.value=!0,setTimeout(()=>x.value=!1,150)}function K(){return C(this,null,function*(){yield Promise.all([H("form"),H("list")]),A(),e.success("保存成功")})}function H(s){return C(this,null,function*(){let l=g[s],T={cgJs:f[s],cgJsType:s};if(!c[s]||l.cgJs===T.cgJs)return;let M=!!l.id;M&&(T=Object.assign({},l,T)),yield Y(r.value,T,M),t.addEnhanceJs({code:r.value,str:T.cgJs,type:T.cgJsType,date:new Date().getTime()})})}function U(){A()}function V(s){return C(this,null,function*(){a.value=s;try{if(!c[s]){let l=yield Z(r.value,s);Object.assign(g[s],{id:null},l),f[s]=g[s].cgJs,c[s]=!0}}catch(l){}setTimeout(()=>{s=="list"?y.value.refresh():m.value.refresh()},150)})}function I(){B.openModal(!0,{code:r.value,type:a.value})}function G(s){f[a.value]!=s&&(i.value=!0,f[a.value]=s)}function _(){a.value==="form"?R(d.value,a.value,m.value):R(d.value,a.value,y.value)}return{formEditorRef:m,listEditorRef:y,reloading:x,enhanceValues:f,enhanceType:a,showHistory:p,aiTestMode:P,tableName:d,genEnhanceJsData:R,onGenTestData:_,onChangeType:V,onCodeChange:G,onShowHistory:I,onSubmit:K,onCancel:U,registerModal:O,registerEnhanceJsHistory:D,listKeyWords:J,formKeyWords:N,handleGo:s=>{window.open(`https://help.jeecg.com/java/online/enhanceJs/${s}`)},codeEditorHeight:u,handleFullScreenChange:s=>{s?u.value=`${document.documentElement.clientHeight-250}px`:u.value="240px"}}}}),ue={class:"titleBox"},pe={class:"titleBox"};function ce(e,t,m,y,g,a){const r=v("QuestionCircleOutlined"),p=v("Tooltip"),i=v("JCodeEditor"),d=re,f=ne,c=v("a-button"),x=ae,J=v("EnhanceJsHistory"),N=v("BasicModal");return k(),w(N,{onRegister:e.registerModal,title:"JS增强",width:800,onFullScreen:e.handleFullScreenChange},{footer:o(()=>[n(x,null,{default:o(()=>[n(c,{onClick:e.onCancel},{default:o(()=>[...t[9]||(t[9]=[E("关闭",-1)])]),_:1},8,["onClick"]),n(c,{type:"primary",onClick:e.onSubmit},{default:o(()=>[...t[10]||(t[10]=[E("确定",-1)])]),_:1},8,["onClick"])]),_:1}),n(x,{style:{float:"left"}},{default:o(()=>[e.showHistory?(k(),w(c,{key:0,onClick:e.onShowHistory},{default:o(()=>[...t[11]||(t[11]=[E("查看历史版本",-1)])]),_:1},8,["onClick"])):S("v-if",!0),e.aiTestMode?(k(),w(c,{key:1,onClick:e.onGenTestData},{default:o(()=>[...t[12]||(t[12]=[E("生成测试数据",-1)])]),_:1},8,["onClick"])):S("v-if",!0)]),_:1})]),default:o(()=>[n(f,{activeKey:e.enhanceType,"onUpdate:activeKey":t[4]||(t[4]=u=>e.enhanceType=u),onChange:e.onChangeType},{default:o(()=>[n(d,{key:"form",forceRender:""},{tab:o(()=>[b("div",ue,[t[6]||(t[6]=b("span",{class:"title"},"form",-1)),n(p,null,{title:o(()=>[...t[5]||(t[5]=[b("span",null,"表单js增强文档",-1)])]),default:o(()=>[n(r,{onClick:t[0]||(t[0]=u=>e.handleGo("form"))})]),_:1})])]),default:o(()=>[!e.reloading&&e.enhanceType==="form"?(k(),w(i,{key:0,ref:"formEditorRef",value:e.enhanceValues.form,"onUpdate:value":t[1]||(t[1]=u=>e.enhanceValues.form=u),language:"javascript",fullScreen:!0,lineNumbers:!1,height:e.codeEditorHeight,"language-change":!1,onChange:e.onCodeChange,keywords:e.formKeyWords,placeholder:`代码提示技巧：
全局对象: this.调用属性或方法
事件方法：beforeSubmit、loaded、onlChange、getAction、postAction、putAction、deleteAction、deleteAction、openCustomModal等`},null,8,["value","height","onChange","keywords"])):S("v-if",!0)]),_:1}),n(d,{key:"list",forceRender:""},{tab:o(()=>[b("div",pe,[t[8]||(t[8]=b("span",{class:"title"},"list",-1)),n(p,null,{title:o(()=>[...t[7]||(t[7]=[b("span",null,"列表js增强文档",-1)])]),default:o(()=>[n(r,{onClick:t[2]||(t[2]=u=>e.handleGo("list"))})]),_:1})])]),default:o(()=>[!e.reloading&&e.enhanceType==="list"?(k(),w(i,{key:0,ref:"listEditorRef",value:e.enhanceValues.list,"onUpdate:value":t[3]||(t[3]=u=>e.enhanceValues.list=u),language:"javascript",fullScreen:!0,lineNumbers:!1,height:e.codeEditorHeight,"language-change":!1,onChange:e.onCodeChange,keywords:e.listKeyWords,placeholder:`代码提示技巧：
全局对象: this.调用属性或方法 
事件方法：beforeDelete、beforeEdit、getAction、postAction、putAction、deleteAction、deleteAction、openCustomModal等`},null,8,["value","height","onChange","keywords"])):S("v-if",!0)]),_:1})]),_:1},8,["activeKey","onChange"]),n(J,{onRegister:e.registerEnhanceJsHistory},null,8,["onRegister"])]),_:1},8,["onRegister","onFullScreen"])}const tt=oe(de,[["render",ce],["__scopeId","data-v-ab9be7ae"],["__file","/Users/xiaobai/Deveploer/workspace/company/lingxi/JeecgBoot/jeecgboot-vue3/src/views/super/online/cgform/components/enhance/EnhanceJsModal.vue"]]);export{tt as default};
