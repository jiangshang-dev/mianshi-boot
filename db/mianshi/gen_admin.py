#!/usr/bin/env python3
"""Generate Jeecg admin mappers/services/controllers and Vue3 CRUD pages."""
from pathlib import Path

BIZ = Path("/Users/xiaobai/DevEcoStudioProjects/mianshi-boot/jeecg-boot/jeecg-module-mianshi/jeecg-module-mianshi-biz/src/main/java/org/jeecg/modules/mianshi")
VUE = Path("/Users/xiaobai/DevEcoStudioProjects/mianshi-boot/jeecgboot-vue3/src/views/mianshi")

# existing mapper/service already present
SKIP_SERVICE = {"CoCategory", "CoQuestion"}

MODULES = [
    {
        "class": "CoCategory",
        "service": "CoCategoryService",
        "req": "/mianshi/category",
        "vue": "category",
        "title": "题库分类",
        "input_id": True,
        "search": [("name", "名称"), ("groupName", "分组"), ("parentId", "父分类")],
        "columns": [
            ("id", "分类ID", 160),
            ("name", "名称", 120),
            ("icon", "图标", 80),
            ("parentId", "父分类", 140),
            ("groupName", "分组", 120),
            ("orderNum", "排序", 80),
            ("articleCount", "题目数", 80),
            ("status", "状态", 80),
        ],
        "form": [
            ("id", "分类ID", "Input", True, "如 java 或 java.basis"),
            ("name", "名称", "Input", True, None),
            ("icon", "图标", "Input", False, "emoji，如 ☕"),
            ("parentId", "父分类ID", "Input", False, "顶级留空"),
            ("groupName", "分组", "Input", False, "技术方向 / 大厂真题 / 高频精选"),
            ("source", "来源", "Input", False, None),
            ("path", "路径", "Input", False, None),
            ("orderNum", "排序", "InputNumber", False, None),
            ("articleCount", "题目数", "InputNumber", False, None),
            ("status", "状态", "status", False, None),
        ],
        "extra_java": True,
    },
    {
        "class": "CoQuestion",
        "service": "CoQuestionService",
        "req": "/mianshi/question",
        "vue": "question",
        "title": "题目管理",
        "input_id": True,
        "search": [("title", "标题"), ("categoryId", "分类ID"), ("difficulty", "难度")],
        "columns": [
            ("id", "题目ID", 140),
            ("title", "标题", 280),
            ("categoryName", "分类", 140),
            ("difficulty", "难度", 80),
            ("hot", "热门", 70),
            ("viewCount", "浏览", 70),
            ("status", "状态", 70),
        ],
        "form": [
            ("id", "题目ID", "Input", True, "如 java-basis-1"),
            ("title", "标题", "Input", True, None),
            ("categoryId", "分类ID", "Input", True, "对应分类表 ID"),
            ("categoryName", "分类名称", "Input", False, None),
            ("tags", "标签", "Input", False, 'JSON 数组，如 ["集合","高频"]'),
            ("difficulty", "难度", "Input", False, "初级/中级/高频/困难"),
            ("hot", "热门", "hot", False, None),
            ("knowledgePoints", "知识点", "Input", False, 'JSON 数组'),
            ("content", "标准答案", "InputTextArea", False, None),
            ("interviewAnswer", "面试回答", "InputTextArea", False, None),
            ("viewCount", "浏览次数", "InputNumber", False, None),
            ("status", "状态", "status", False, None),
        ],
    },
    {
        "class": "CoInterviewQuestion",
        "service": "CoInterviewQuestionService",
        "req": "/mianshi/interviewQuestion",
        "vue": "interviewQuestion",
        "title": "模拟面试题",
        "search": [("role", "岗位"), ("difficulty", "难度"), ("topic", "主题")],
        "columns": [
            ("role", "岗位", 120),
            ("level", "经验", 100),
            ("difficulty", "难度", 80),
            ("topic", "主题", 120),
            ("question", "问题", 280),
            ("orderNum", "排序", 70),
            ("status", "状态", 70),
        ],
        "form": [
            ("role", "岗位", "Input", True, "如 Java 后端"),
            ("level", "经验", "Input", False, "如 1～3 年"),
            ("difficulty", "难度", "Input", False, "简单/中等/困难/大厂"),
            ("topic", "主题", "Input", False, None),
            ("question", "主问题", "InputTextArea", True, None),
            ("keywords", "关键词", "Input", False, "JSON 数组"),
            ("followUp", "追问", "InputTextArea", False, None),
            ("orderNum", "排序", "InputNumber", False, None),
            ("status", "状态", "status", False, None),
        ],
    },
    {
        "class": "CoAppUser",
        "service": "CoAppUserService",
        "req": "/mianshi/appUser",
        "vue": "appUser",
        "title": "App用户",
        "search": [("displayName", "昵称"), ("openId", "OpenID"), ("phone", "手机号")],
        "columns": [
            ("displayName", "昵称", 140),
            ("openId", "OpenID", 200),
            ("phone", "手机号", 120),
            ("loginType", "登录方式", 100),
            ("status", "状态", 80),
            ("lastLoginTime", "最后登录", 170),
        ],
        "form": [
            ("openId", "华为OpenID", "Input", True, None),
            ("unionId", "UnionID", "Input", False, None),
            ("displayName", "昵称", "Input", False, None),
            ("avatarUrl", "头像URL", "Input", False, None),
            ("loginType", "登录方式", "Input", False, None),
            ("phone", "手机号", "Input", False, None),
            ("status", "状态", "status", False, None),
        ],
    },
    {
        "class": "CoResume",
        "service": "CoResumeService",
        "req": "/mianshi/resume",
        "vue": "resume",
        "title": "简历管理",
        "search": [("userId", "用户ID"), ("fileName", "文件名"), ("parseStatus", "解析状态")],
        "columns": [
            ("userId", "用户ID", 160),
            ("fileName", "文件名", 180),
            ("parseStatus", "解析状态", 100),
            ("isCurrent", "当前", 70),
            ("textPreview", "预览", 240),
        ],
        "form": [
            ("userId", "用户ID", "Input", True, None),
            ("fileName", "文件名", "Input", True, None),
            ("fileUrl", "文件路径", "Input", False, None),
            ("parseStatus", "解析状态", "Input", False, "pending/done/failed"),
            ("isCurrent", "当前简历", "hot", False, None),
            ("textPreview", "预览摘要", "InputTextArea", False, None),
            ("textContent", "解析全文", "InputTextArea", False, None),
            ("parseError", "失败原因", "Input", False, None),
        ],
    },
    {
        "class": "CoUserFavorite",
        "service": "CoUserFavoriteService",
        "req": "/mianshi/favorite",
        "vue": "favorite",
        "title": "收藏记录",
        "search": [("userId", "用户ID"), ("questionId", "题目ID")],
        "columns": [
            ("userId", "用户ID", 160),
            ("questionId", "题目ID", 160),
            ("questionTitle", "标题", 280),
            ("createTime", "收藏时间", 170),
        ],
        "form": [
            ("userId", "用户ID", "Input", True, None),
            ("questionId", "题目ID", "Input", True, None),
            ("questionTitle", "题目标题", "Input", False, None),
        ],
    },
    {
        "class": "CoUserStudyDaily",
        "service": "CoUserStudyDailyService",
        "req": "/mianshi/studyDaily",
        "vue": "studyDaily",
        "title": "学习统计",
        "search": [("userId", "用户ID")],
        "columns": [
            ("userId", "用户ID", 160),
            ("studyDate", "日期", 120),
            ("questionCount", "刷题数", 90),
            ("minutes", "分钟", 80),
            ("masteredCount", "新掌握", 90),
            ("toReviewCount", "待复习", 90),
        ],
        "form": [
            ("userId", "用户ID", "Input", True, None),
            ("studyDate", "学习日期", "DatePicker", True, None),
            ("questionCount", "刷题数", "InputNumber", False, None),
            ("minutes", "分钟", "InputNumber", False, None),
            ("masteredCount", "新掌握", "InputNumber", False, None),
            ("toReviewCount", "待复习", "InputNumber", False, None),
        ],
    },
    {
        "class": "CoUserCheckin",
        "service": "CoUserCheckinService",
        "req": "/mianshi/checkin",
        "vue": "checkin",
        "title": "打卡记录",
        "search": [("userId", "用户ID")],
        "columns": [
            ("userId", "用户ID", 180),
            ("checkinDate", "打卡日期", 140),
            ("streakCount", "连续天数", 100),
        ],
        "form": [
            ("userId", "用户ID", "Input", True, None),
            ("checkinDate", "打卡日期", "DatePicker", True, None),
            ("streakCount", "连续天数", "InputNumber", False, None),
        ],
    },
    {
        "class": "CoUserQuestionProgress",
        "service": "CoUserQuestionProgressService",
        "req": "/mianshi/progress",
        "vue": "progress",
        "title": "掌握进度",
        "search": [("userId", "用户ID"), ("questionId", "题目ID")],
        "columns": [
            ("userId", "用户ID", 160),
            ("questionId", "题目ID", 160),
            ("mastery", "掌握度", 90),
            ("studyCount", "学习次数", 90),
            ("lastStudiedTime", "最后学习", 170),
        ],
        "form": [
            ("userId", "用户ID", "Input", True, None),
            ("questionId", "题目ID", "Input", True, None),
            ("mastery", "掌握度", "InputNumber", False, None),
            ("studyCount", "学习次数", "InputNumber", False, None),
        ],
    },
    {
        "class": "CoUserWeakTopic",
        "service": "CoUserWeakTopicService",
        "req": "/mianshi/weakTopic",
        "vue": "weakTopic",
        "title": "薄弱知识点",
        "search": [("userId", "用户ID"), ("topicName", "知识点")],
        "columns": [
            ("userId", "用户ID", 160),
            ("topicName", "知识点", 160),
            ("questionId", "题目ID", 140),
            ("score", "薄弱分", 80),
            ("sourceType", "来源", 100),
        ],
        "form": [
            ("userId", "用户ID", "Input", True, None),
            ("topicName", "知识点", "Input", True, None),
            ("questionId", "题目ID", "Input", False, None),
            ("score", "薄弱分", "InputNumber", False, None),
            ("sourceType", "来源", "Input", False, "study/interview"),
        ],
    },
    {
        "class": "CoInterviewSession",
        "service": "CoInterviewSessionService",
        "req": "/mianshi/interviewSession",
        "vue": "interviewSession",
        "title": "模拟面试",
        "search": [("userId", "用户ID"), ("role", "岗位"), ("status", "状态")],
        "columns": [
            ("userId", "用户ID", 140),
            ("role", "岗位", 120),
            ("level", "经验", 100),
            ("difficulty", "难度", 80),
            ("status", "状态", 100),
            ("questionCount", "已答题", 80),
            ("startedAt", "开始时间", 170),
        ],
        "form": [
            ("userId", "用户ID", "Input", True, None),
            ("resumeId", "简历ID", "Input", False, None),
            ("role", "岗位", "Input", True, None),
            ("level", "经验", "Input", True, None),
            ("difficulty", "难度", "Input", True, None),
            ("chatMode", "模式", "Input", False, "text/voice"),
            ("status", "状态", "Input", False, "ongoing/finished/cancelled"),
            ("questionCount", "已答题数", "InputNumber", False, None),
        ],
    },
    {
        "class": "CoInterviewReport",
        "service": "CoInterviewReportService",
        "req": "/mianshi/interviewReport",
        "vue": "interviewReport",
        "title": "面试报告",
        "search": [("sessionId", "会话ID")],
        "columns": [
            ("sessionId", "会话ID", 180),
            ("score", "综合分", 80),
            ("accuracy", "正确性", 80),
            ("depth", "深度", 70),
            ("expression", "表达", 70),
            ("summary", "评语", 280),
        ],
        "form": [
            ("sessionId", "会话ID", "Input", True, None),
            ("score", "综合分", "InputNumber", False, None),
            ("accuracy", "正确性", "InputNumber", False, None),
            ("depth", "深度", "InputNumber", False, None),
            ("expression", "表达", "InputNumber", False, None),
            ("advantages", "优势", "InputTextArea", False, None),
            ("problems", "待提升", "InputTextArea", False, None),
            ("suggestions", "建议", "InputTextArea", False, None),
            ("summary", "评语", "InputTextArea", False, None),
        ],
    },
    {
        "class": "CoAiChatSession",
        "service": "CoAiChatSessionService",
        "req": "/mianshi/aiSession",
        "vue": "aiSession",
        "title": "AI会话",
        "search": [("userId", "用户ID"), ("questionId", "题目ID")],
        "columns": [
            ("userId", "用户ID", 160),
            ("questionId", "题目ID", 140),
            ("questionTitle", "题目标题", 280),
            ("createTime", "创建时间", 170),
        ],
        "form": [
            ("userId", "用户ID", "Input", False, None),
            ("questionId", "题目ID", "Input", True, None),
            ("questionTitle", "题目标题", "Input", False, None),
        ],
    },
]


def write(path: Path, content: str):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(content, encoding="utf-8")
    print("wrote", path)


def mapper_src(cls: str) -> str:
    return f"""package org.jeecg.modules.mianshi.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.jeecg.modules.mianshi.entity.{cls};

public interface {cls}Mapper extends BaseMapper<{cls}> {{
}}
"""


def service_src(cls: str) -> str:
    return f"""package org.jeecg.modules.mianshi.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.mianshi.entity.{cls};
import org.jeecg.modules.mianshi.mapper.{cls}Mapper;
import org.springframework.stereotype.Service;

@Service
public class {cls}Service extends ServiceImpl<{cls}Mapper, {cls}> {{
}}
"""


def controller_src(m: dict) -> str:
    cls = m["class"]
    svc = m["service"]
    req = m["req"]
    title = m["title"]
    extra = ""
    if m.get("extra_java"):
        extra = """
    @GetMapping("/listAll")
    public Result<java.util.List<CoCategory>> listAll() {
        return Result.OK(service.list(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CoCategory>()
                .eq(CoCategory::getStatus, 1)
                .orderByAsc(CoCategory::getOrderNum)));
    }
"""
    add_id = ""
    if m.get("input_id"):
        add_id = """
        if (org.apache.commons.lang3.StringUtils.isBlank(entity.getId())) {
            return Result.error("主键ID不能为空");
        }
"""
    return f"""package org.jeecg.modules.mianshi.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.mianshi.entity.{cls};
import org.jeecg.modules.mianshi.service.{svc};
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.Arrays;

@Slf4j
@Tag(name = "码上Offer-{title}")
@RestController
@RequestMapping("{req}")
public class {cls}AdminController extends JeecgController<{cls}, {svc}> {{

    @Operation(summary = "{title}-分页列表")
    @GetMapping("/list")
    public Result<IPage<{cls}>> list({cls} query,
                                    @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                    @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                    HttpServletRequest req) {{
        QueryWrapper<{cls}> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        return Result.OK(service.page(new Page<>(pageNo, pageSize), qw));
    }}
{extra}
    @AutoLog(value = "{title}-添加")
    @Operation(summary = "{title}-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody {cls} entity) {{
        {add_id}service.save(entity);
        return Result.OK("添加成功!");
    }}

    @AutoLog(value = "{title}-编辑")
    @Operation(summary = "{title}-编辑")
    @RequestMapping(value = "/edit", method = {{RequestMethod.PUT, RequestMethod.POST}})
    public Result<String> edit(@RequestBody {cls} entity) {{
        service.updateById(entity);
        return Result.OK("编辑成功!");
    }}

    @AutoLog(value = "{title}-删除")
    @Operation(summary = "{title}-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {{
        service.removeById(id);
        return Result.OK("删除成功!");
    }}

    @AutoLog(value = "{title}-批量删除")
    @Operation(summary = "{title}-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {{
        service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功!");
    }}

    @Operation(summary = "{title}-详情")
    @GetMapping("/queryById")
    public Result<{cls}> queryById(@RequestParam String id) {{
        {cls} entity = service.getById(id);
        if (entity == null) {{
            return Result.error("未找到对应数据");
        }}
        return Result.OK(entity);
    }}

    @RequestMapping("/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, {cls} query) {{
        return super.exportXls(request, query, {cls}.class, "{title}");
    }}

    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {{
        return super.importExcel(request, response, {cls}.class);
    }}
}}
"""


STATUS_OPTS = """{
          options: [
            { label: '启用', value: 1 },
            { label: '禁用', value: 0 },
          ],
        }"""
HOT_OPTS = """{
          options: [
            { label: '是', value: 1 },
            { label: '否', value: 0 },
          ],
        }"""


def ts_column(col) -> str:
    field, title, width = col
    extra = ""
    if field == "status":
        extra = """
    customRender: ({ text }) => (text === 1 || text === '1' ? '启用' : '禁用'),"""
    if field == "hot" or field == "isCurrent":
        extra = """
    customRender: ({ text }) => (text === 1 || text === '1' ? '是' : '否'),"""
    return f"""  {{
    title: '{title}',
    dataIndex: '{field}',
    width: {width},{extra}
  }},"""


def ts_search(item) -> str:
    field, label = item
    return f"""  {{
    field: '{field}',
    label: '{label}',
    component: 'Input',
    colProps: {{ span: 6 }},
  }},"""


def ts_form(item, input_id: bool) -> str:
    field, label, comp, required, help = item
    if field == "id" and not input_id:
        return f"""  {{
    label: '主键',
    field: 'id',
    component: 'Input',
    show: false,
  }},"""
    real_comp = comp
    props = ""
    if comp == "status":
        real_comp = "Select"
        props = f"\n    componentProps: {STATUS_OPTS},"
    elif comp == "hot":
        real_comp = "Select"
        props = f"\n    componentProps: {HOT_OPTS},"
    elif comp == "InputTextArea":
        props = """
    componentProps: { rows: 5 },"""
    elif comp == "DatePicker":
        props = """
    componentProps: { valueFormat: 'YYYY-MM-DD' },"""
    req = "\n    required: true," if required else ""
    help_s = f"\n    helpMessage: '{help}'," if help else ""
    return f"""  {{
    field: '{field}',
    label: '{label}',
    component: '{real_comp}',{req}{help_s}{props}
  }},"""


def data_ts(m: dict) -> str:
    cols = "\n".join(ts_column(c) for c in m["columns"])
    search = "\n".join(ts_search(s) for s in m["search"])
    forms = []
    if not m.get("input_id"):
        forms.append("  {\n    label: '主键',\n    field: 'id',\n    component: 'Input',\n    show: false,\n  },")
    for item in m["form"]:
        forms.append(ts_form(item, m.get("input_id", False)))
    form_body = "\n".join(forms)
    return f"""import {{ BasicColumn, FormSchema }} from '/@/components/Table';

export const columns: BasicColumn[] = [
{cols}
];

export const searchFormSchema: FormSchema[] = [
{search}
];

export const formSchema: FormSchema[] = [
{form_body}
];
"""


def api_ts(m: dict) -> str:
    req = m["req"]
    return f"""import {{ defHttp }} from '/@/utils/http/axios';
import {{ Modal }} from 'ant-design-vue';

enum Api {{
  list = '{req}/list',
  save = '{req}/add',
  edit = '{req}/edit',
  get = '{req}/queryById',
  delete = '{req}/delete',
  deleteBatch = '{req}/deleteBatch',
  importExcel = '{req}/importExcel',
  exportXls = '{req}/exportXls',
}}

export const getExportUrl = Api.exportXls;
export const getImportUrl = Api.importExcel;

export const list = (params) => defHttp.get({{ url: Api.list, params }});

export const saveOrUpdate = (params, isUpdate) => {{
  return defHttp.post({{ url: isUpdate ? Api.edit : Api.save, params }});
}};

export const queryById = (params) => defHttp.get({{ url: Api.get, params }});

export const deleteOne = (params, handleSuccess) => {{
  return defHttp.delete({{ url: Api.delete, data: params }}, {{ joinParamsToUrl: true }}).then(() => {{
    handleSuccess();
  }});
}};

export const batchDelete = (params, handleSuccess) => {{
  Modal.confirm({{
    title: '确认删除',
    content: '是否删除选中数据',
    okText: '确认',
    cancelText: '取消',
    onOk: () => {{
      return defHttp.delete({{ url: Api.deleteBatch, data: params }}, {{ joinParamsToUrl: true }}).then(() => {{
        handleSuccess();
      }});
    }},
  }});
}};
"""


def index_vue(m: dict) -> str:
    vue = m["vue"]
    title = m["title"]
    return f"""<template>
  <div>
    <BasicTable @register="registerTable" :rowSelection="rowSelection">
      <template #tableTitle>
        <a-button type="primary" preIcon="ant-design:plus-outlined" @click="handleAdd">新增</a-button>
        <a-button type="primary" preIcon="ant-design:export-outlined" @click="onExportXls">导出</a-button>
        <j-upload-button type="primary" preIcon="ant-design:import-outlined" @click="onImportXls">导入</j-upload-button>
        <a-dropdown v-if="selectedRowKeys.length > 0">
          <template #overlay>
            <a-menu>
              <a-menu-item key="1" @click="batchHandleDelete">
                <Icon icon="ant-design:delete-outlined"></Icon>
                删除
              </a-menu-item>
            </a-menu>
          </template>
          <a-button>
            批量操作
            <Icon icon="ant-design:down-outlined"></Icon>
          </a-button>
        </a-dropdown>
      </template>
      <template #action="{{ record }}">
        <TableAction :actions="getActions(record)" />
      </template>
    </BasicTable>
    <EditModal @register="registerModal" @success="reload" />
  </div>
</template>
<script lang="ts" name="mianshi-{vue}" setup>
  import {{ BasicTable, TableAction }} from '/@/components/Table';
  import {{ useModal }} from '/@/components/Modal';
  import {{ list, deleteOne, batchDelete, getExportUrl, getImportUrl }} from './{vue}.api';
  import {{ columns, searchFormSchema }} from './{vue}.data';
  import EditModal from './{vue[0].upper() + vue[1:]}Modal.vue';
  import {{ useListPage }} from '/@/hooks/system/useListPage';

  const [registerModal, {{ openModal }}] = useModal();
  const {{ onExportXls, onImportXls, tableContext }} = useListPage({{
    designScope: 'mianshi-{vue}',
    tableProps: {{
      title: '{title}',
      api: list,
      columns,
      formConfig: {{ schemas: searchFormSchema }},
      actionColumn: {{ width: 140 }},
      showIndexColumn: true,
    }},
    exportConfig: {{ name: '{title}', url: getExportUrl }},
    importConfig: {{ url: getImportUrl }},
  }});

  const [registerTable, {{ reload }}, {{ rowSelection, selectedRowKeys }}] = tableContext;

  function getActions(record) {{
    return [
      {{ label: '编辑', onClick: handleEdit.bind(null, record) }},
      {{
        label: '删除',
        popConfirm: {{ title: '是否确认删除', confirm: handleDelete.bind(null, record) }},
      }},
    ];
  }}

  function handleAdd() {{
    openModal(true, {{ isUpdate: false }});
  }}

  function handleEdit(record) {{
    openModal(true, {{ record, isUpdate: true }});
  }}

  async function handleDelete(record) {{
    await deleteOne({{ id: record.id }}, reload);
  }}

  async function batchHandleDelete() {{
    await batchDelete({{ ids: selectedRowKeys.value }}, () => {{
      selectedRowKeys.value = [];
      reload();
    }});
  }}
</script>
"""


def modal_vue(m: dict) -> str:
    vue = m["vue"]
    title = m["title"]
    return f"""<template>
  <BasicModal v-bind="$attrs" @register="registerModal" :title="getTitle" @ok="handleSubmit" :width="800">
    <BasicForm @register="registerForm" />
  </BasicModal>
</template>
<script lang="ts" setup>
  import {{ ref, computed, unref }} from 'vue';
  import {{ BasicModal, useModalInner }} from '/@/components/Modal';
  import {{ BasicForm, useForm }} from '/@/components/Form/index';
  import {{ formSchema }} from './{vue}.data';
  import {{ saveOrUpdate, queryById }} from './{vue}.api';

  const emit = defineEmits(['success', 'register']);
  const isUpdate = ref(true);
  const [registerForm, {{ resetFields, setFieldsValue, validate }}] = useForm({{
    schemas: formSchema,
    showActionButtonGroup: false,
    labelWidth: 110,
  }});
  const [registerModal, {{ setModalProps, closeModal }}] = useModalInner(async (data) => {{
    await resetFields();
    setModalProps({{ confirmLoading: false }});
    isUpdate.value = !!data?.isUpdate;
    if (unref(isUpdate)) {{
      const record = await queryById({{ id: data.record.id }});
      await setFieldsValue({{ ...record }});
    }}
  }});
  const getTitle = computed(() => (!unref(isUpdate) ? '新增{title}' : '编辑{title}'));

  async function handleSubmit() {{
    try {{
      const values = await validate();
      setModalProps({{ confirmLoading: true }});
      await saveOrUpdate(values, isUpdate.value);
      closeModal();
      emit('success');
    }} finally {{
      setModalProps({{ confirmLoading: false }});
    }}
  }}
</script>
"""


def modal_filename(vue: str) -> str:
    return vue[0].upper() + vue[1:] + "Modal.vue"


def main():
    existing_mappers = {"CoCategory", "CoQuestion"}
    for m in MODULES:
        cls = m["class"]
        if cls not in existing_mappers:
            write(BIZ / "mapper" / f"{cls}Mapper.java", mapper_src(cls))
        if cls not in SKIP_SERVICE:
            write(BIZ / "service" / f"{cls}Service.java", service_src(cls))
        write(BIZ / "controller/admin" / f"{cls}AdminController.java", controller_src(m))

        vdir = VUE / m["vue"]
        write(vdir / f"{m['vue']}.api.ts", api_ts(m))
        write(vdir / f"{m['vue']}.data.ts", data_ts(m))
        write(vdir / "index.vue", index_vue(m))
        write(vdir / modal_filename(m["vue"]), modal_vue(m))


if __name__ == "__main__":
    main()
