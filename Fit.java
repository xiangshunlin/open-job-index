package org.openjobs.catalog;
import java.util.*;
import java.util.regex.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
public final class Fit{
 static String match(String re,String s){Matcher m=Pattern.compile(re,Pattern.CASE_INSENSITIVE).matcher(s);return m.find()?m.group():"";}
 static String day(int minus){return LocalDate.now().minusDays(minus).format(DateTimeFormatter.BASIC_ISO_DATE);}
 static Map<String,String> splitDigest(String html){
  Map<String,String> groups=new LinkedHashMap<>();
  int offset=html.indexOf("class=\"v_news_content\"");
  if(offset<0)return groups;
  String clean=html.substring(offset).split("上一条|下一条|</div>",2)[0];
  String title="";
  for(String para:clean.split("(?i)</p>")){
   String part=Feed.text(para);
   Matcher m=Pattern.compile("(?:.*?\">\\s*)?\\d{1,2}[.、．]\\s*(.{3,110})").matcher(part);
   if(m.matches()){
    title=m.group(1);
    if(Feed.skip.matcher(title).find())title="";
   }else if(!title.isEmpty())groups.put(title,groups.containsKey(title)?groups.get(title)+" "+part:part);
  }
  return groups;
 }
 static String excerpt(String raw){
  if(raw.isEmpty()||raw.contains("aliyun_waf")||raw.contains("Security Verification"))return "";
  int p=Math.max(raw.indexOf("class=\"v_news_content\""),raw.indexOf("class=\"TRS_Editor\""));
  if(p>0)raw=raw.substring(p);
  String body=Feed.text(raw).split("上一条|版权所有|下一条|【关闭窗口】|相关推荐|其他职位|相关职位|友情链接",2)[0];
  if(body.contains("当前位置"))body=body.substring(body.lastIndexOf("当前位置"));
  return body.substring(0,Math.min(5000,body.length()));
 }
 static String[] analyze(String title,String raw,int source){
  String body=excerpt(raw);
  boolean digest=title.contains("汇总");String text=title+" "+body;
  String field=match("内外业|野外(?:工作|考察|观测|调查|采样|作业|监测|测量|勘查|试验)|外业(?:调查|测量|采集|工作|作业|观测|勘察)|地面验证|现场采样|驻站观测|高原科考|样地调查|土壤样品采集|无人机航测|测风塔安装|地面采样|测量外业|勘测外业|常驻野外|外业测绘|水文测验|现场勘测|开展外业|开展野外|驻野外|出野外|野外采集|野外实测|野外勘察|野外踏勘|外业采样|野外科考|野外取样|野外调查",text.replaceAll("(?:无需|没有|不含|不涉及|不需要|无须|不出|无|不做)[^，。；]{0,5}(?:野外|外业|出差|现场采样|驻站观测|高原科考|无人机航测|地面验证)",""));
  String place=match("(?:工作地(?:点|区)?|办公地(?:点)?|常驻地|岗位地点|工作城市)[：:为\\s]{0,4}(?:四川省?\\s*)?成都",text);
  String cd=digest?"":!place.isEmpty()?"成都办公":(source==0||title.contains("成都")||title.contains("中铁二院"))?"成都相关":"";
  String skill=match("遥感|水文|地理信息|GIS|测绘|气象|气候|测量工程|地信工程|勘测设计工程师|国土变更|地质大队|环境调查|国土调查|自然资源调查|生态修复|水土保持|航测|积雪|雪冰|冰川|大气科学|生态监测|地灾|地质灾害|水资源|风资源|风能资源|空间分析|环境监测|生态调查|光谱|无人机",text);
  String org=match("央企|国有企业|国企|工程设计研究|规划设计|勘察院|勘测院|电建|能建|华能|中铁|中建|国网|国家电网|三峡集团|水电|勘测设计|设计院|设计研究院|四川省自然资源|川资|蜀道|勘察设计|自然资源投资",title);
  String blocked=match("已截止|招聘结束|仅限博士|只招博士|仅招博士|博士后岗位|博士研究生及以上|博士研究生学历及以上|(?:年毕业的|要求为|学历要求[：:]\\s*)博士研究生",text);
  if(!blocked.contains("只招")&&!blocked.contains("仅")&&!match("硕士(?:及以上|研究生及以上|研究生或博士)|硕博",text).isEmpty()&&!blocked.contains("截止"))blocked="";
  String limit="";
  Matcher m=Pattern.compile("(?:截止(?:时间|日期)?|投递简历)[：:为\\s]{0,6}(20\\d{2})[年./-](\\d{1,2})[月./-](\\d{1,2})日?").matcher(body);
  if(!digest&&m.find())limit=String.format(Locale.ROOT,"%s%02d%02d",m.group(1),Integer.parseInt(m.group(2)),Integer.parseInt(m.group(3)));
  String salary=match("(?:税前)?月薪[：:约为\\s]{0,3}\\d{4,6}(?:\\s*[-至~—]\\s*\\d{4,6})?\\s*元",text);
  if(digest){field="";skill="";blocked="";salary="";}
  return new String[]{field,cd,skill,org,blocked,limit,salary};
 }
}

