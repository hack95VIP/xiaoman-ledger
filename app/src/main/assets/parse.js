'use strict';
/* 本地规则解析：语音文本 / 截图 OCR 文本 → {t,amt,cat,note,ts} */
(function(G){
const CN_D={'零':0,'〇':0,'一':1,'二':2,'两':2,'三':3,'四':4,'五':5,'六':6,'七':7,'八':8,'九':9};
function cnInt(s){let total=0,sec=0,num=0,last=0,zero=false;const U={'十':10,'百':100,'千':1000};
 for(const ch of s){if(ch in CN_D){num=CN_D[ch];if(ch=='零'||ch=='〇')zero=true}else if(U[ch]){sec+=(num||(ch=='十'?1:0))*U[ch];last=U[ch];num=0;zero=false}else if(ch=='万'){total+=(sec+num)*10000;sec=0;num=0;last=10000;zero=false}}
 if(num&&!zero&&last>=100&&s.length>1)num*=last/10;return total+sec+num}
function cnNum(s){const p=s.split('点');let v=cnInt(p[0]);if(p[1])v=parseFloat(v+'.'+[...p[1]].map(c=>CN_D[c]!=null?CN_D[c]:'').join(''));return v}
function normCN(s){return s.replace(/[零〇一二两三四五六七八九十百千万点]+/g,(run,i,all)=>{
 if(!/[零〇一二两三四五六七八九十]/.test(run))return run;
 const nx=all[i+run.length]||'',pv=all[i-1]||'';
 if(run.length>=2||/[块元钱毛角号月日天个k]/.test(nx)||/[块元]/.test(pv)){let tail='';if(run.endsWith('点')){tail='点';run=run.slice(0,-1)}return String(cnNum(run))+tail}
 return run})}
/* 分类关键词（键为默认分类的中文存储名） */
const KW={out:{
 '餐饮':['饭','餐','吃','外卖','咖啡','奶茶','美团','饿了么','肯德基','麦当劳','星巴克','瑞幸','火锅','烧烤','面','小吃','零食','水果','饮料','喜茶','蜜雪','包子','食堂','夜宵','coffee','lunch','dinner','breakfast','food','meal','restaurant','snack','tea'],
 '交通':['地铁','公交','打车','滴滴','出租','高铁','火车','机票','飞机','加油','油费','停车','过路','单车','哈啰','车费','uber','taxi','bus','metro','subway','gas','parking','train','flight'],
 '购物':['淘宝','京东','拼多多','天猫','衣服','鞋','包包','商场','购物','唯品会','抖音商城','网购','旗舰店','专卖店','优衣库','t恤','男装','女装','裤','数码','耳机','shopping','clothes','shoes','amazon','taobao'],
 '日用':['超市','日用','纸巾','洗发','牙膏','便利店','生活用品','盒马','711','全家','罗森','洗衣','grocery','groceries','supermarket'],
 '娱乐':['电影','游戏','ktv','唱歌','演唱会','门票','旅游','景点','会员','爱奇艺','腾讯视频','网易云','steam','movie','game','cinema','concert','netflix'],
 '住房':['房租','租金','物业','水费','电费','燃气','宽带','房贷','rent','mortgage','utility','electricity'],
 '医疗':['医院','药','看病','挂号','体检','诊所','牙医','hospital','medicine','doctor','pharmacy'],
 '通讯':['话费','流量','手机费','移动','联通','电信','phone bill','mobile','data plan'],
 '人情':['红包','礼物','份子','请客','送礼','礼金','gift','treat']},
in:{'工资':['工资','薪水','薪资','发薪','salary','paycheck','wage'],'奖金':['奖金','年终','提成','bonus'],'兼职':['兼职','外快','副业','稿费','freelance','part-time','side job'],
 '理财':['理财','利息','收益','基金','股票','分红','interest','dividend','stock','fund']}};
const INC=/工资|薪水|收到|报销|奖金|收入|进账|赚了|兼职|分红|利息|退款|转入|收款|salary|income|received|receive|refund|earned|bonus|reimburse/i;
function guessCat(text,t,cats){const s=text.toLowerCase();let best=null,bl=0;
 for(const[n]of cats[t]||[])if(n&&s.includes(n.toLowerCase())&&n.length*2>bl){best=n;bl=n.length*2}
 const kw=KW[t];for(const c in kw)for(const k of kw[c])if(s.includes(k)&&k.length>bl&&(cats[t]||[]).some(x=>x[0]==c)){best=c;bl=k.length}
 return best}
const WDN={'一':1,'二':2,'三':3,'四':4,'五':5,'六':6,'日':0,'天':0,'1':1,'2':2,'3':3,'4':4,'5':5,'6':6,'7':0};
const EWD=['sunday','monday','tuesday','wednesday','thursday','friday','saturday'];
function parseVoice(raw,cats,now){now=now||new Date();let s=String(raw||'').trim(),d=new Date(now),hour=null;const rm=[];
 const cut=re=>{const m=s.match(re);if(m){s=s.replace(m[0],' ');}return m};
 let m;
 if(m=cut(/(早上|上午|中午|下午|晚上|凌晨)\s*([零一二两三四五六七八九十\d]{1,3})\s*点(半)?/)){let h=/\d/.test(m[2])?+m[2]:cnNum(m[2]);if(/下午|晚上/.test(m[1])&&h<12)h+=12;hour=[h,m[3]?30:0]}
 if(cut(/大前天/))d.setDate(d.getDate()-3);else if(cut(/前天|day before yesterday/i))d.setDate(d.getDate()-2);else if(cut(/昨天|昨日|昨晚|yesterday/i))d.setDate(d.getDate()-1);else cut(/今天|今日|今晚|today|tonight/i);
 if(m=cut(/(上上|上)?(?:个)?(周|星期|礼拜)([一二三四五六日天1-7])/)){const w=WDN[m[3]],cur=(d.getDay()+6)%7,tw=(w+6)%7;d.setDate(d.getDate()-cur+tw-(m[1]=='上上'?14:m[1]?7:0))}
 else if(m=cut(/last\s+(sunday|monday|tuesday|wednesday|thursday|friday|saturday)/i)){const w=EWD.indexOf(m[1].toLowerCase());let back=(d.getDay()-w+7)%7||7;d.setDate(d.getDate()-back)}
 s=normCN(s);
 if(m=cut(/(\d{1,2})\s*月\s*(\d{1,2})\s*[日号]/)){d=new Date(d.getFullYear(),+m[1]-1,+m[2]);if(d>now)d.setFullYear(d.getFullYear()-1)}
 else if(m=cut(/(?:on\s+the\s+)?(\d{1,2})(?:\s*[号日]|st|nd|rd|th)(?![\d.])/i)){const x=new Date(d.getFullYear(),d.getMonth(),+m[1]);if(x>now)x.setMonth(x.getMonth()-1);d=x}
 /* 金额 */
 let amt=0;if(!/[块元]/.test(s)&&(m=s.match(/(\d)\s*[毛角]/))&&!/\d\s*[^\d毛角\s]/.test(s.replace(m[0],''))){amt=+m[1]/10;s=s.replace(m[0],' ').replace('钱',' ')}
 const re=/([¥￥$])?\s*(\d+(?:\.\d+)?)\s*([kK千wW万])?\s*(块钱|块|元|圆|rmb|yuan|dollars?|bucks?)?(?:\s*(\d)(?![\d.])\s*(?:毛|角)?)?/gi;let best=null;
 if(!amt)for(const x of s.matchAll(re)){const sc=(x[1]||x[4]?2:0)+(x[3]?1:0);if(!best||sc>best.sc)best={x,sc}}
 if(best&&!amt){const x=best.x;amt=parseFloat(x[2]);if(x[3])amt*=/[kK千]/.test(x[3])?1e3:1e4;if(x[5]&&/块|元/.test(x[4]||''))amt+=+x[5]/10;s=s.replace(x[0],' ')}
  const t=INC.test(raw)?'in':'out';const cat=guessCat(raw,t,cats)||(cats[t]&&cats[t].some(c=>c[0]=='其他')?'其他':(cats[t]||[[''] ])[0][0]);
 let note=s.replace(/花了|花费|花|用了|付了|支付|付款|消费|收到了?|一共|总共|共计|买了|spent|spend|paid|pay|for|on|got|received/gi,' ').replace(/[，。,.!！?？、:：]/g,' ').replace(/\s+/g,' ').trim();
 note=note.replace(/^(了|的)\s*/,'').replace(/\s*(了|的)$/,'').trim();if(note==cat)note='';
 if(hour)d.setHours(hour[0],hour[1],0,0);else d.setHours(now.getHours(),now.getMinutes(),0,0);
 return{t,amt:Math.round(amt*100)/100,cat,note:note.slice(0,30),ts:+d}}
/* 支付截图 OCR */
function parseReceipt(raw,cats,now){now=now||new Date();const text=String(raw||'').replace(/[，]/g,',');const L=text.split(/\n+/).map(x=>x.trim()).filter(Boolean);
 const num=s=>{const m=String(s).replace(/,/g,'').match(/[-−+]?\s*[¥￥]?\s*(\d+(?:\.\d{1,2})?)/);return m?parseFloat(m[1]):null};
 let amt=null,sign='';
 const LBL=/^(付款金额|实付款|实付金额|实付|支付金额|实际支付|订单金额|交易金额|合计|总计|应付|金额)\s*[:：]?\s*(.*)$/;
 for(let i=0;i<L.length&&amt==null;i++){const m=L[i].match(LBL);if(m){amt=num(m[2])!=null&&/\d/.test(m[2])?num(m[2]):(L[i+1]&&/^[-−+]?\s*[¥￥]?\s*\d/.test(L[i+1])?num(L[i+1]):null)}}
 if(amt==null)for(const l of L){const m=l.replace(/,/g,'').match(/^([-−+])\s*[¥￥]?\s*(\d+\.\d{2})$/);if(m){amt=+m[2];sign=m[1];break}}
 if(amt==null)for(const l of L){const m=l.replace(/,/g,'').match(/[¥￥]\s*(\d+(?:\.\d{1,2})?)/);if(m){amt=+m[1];break}}
 if(amt==null)for(const l of L){const m=l.replace(/,/g,'').match(/^(\d+\.\d{2})$/);if(m){amt=+m[1];break}}
 let mer='';const ML=/^(收款方全称|收款方|商户全称|商户名称|商户|商品说明|商品名称|商品|店铺名称|店铺|对方账户|交易对方)\s*[:：]?\s*(.*)$/;const found={};
 for(let i=0;i<L.length;i++){const m=L[i].match(ML);if(m){const v=m[2]||L[i+1]||'';if(!found[m[1]])found[m[1]]=v}}
 const pick=['收款方','商户全称','商户名称','商户','店铺名称','店铺','交易对方','对方账户','收款方全称'];for(const k of pick)if(found[k]){mer=found[k];break}
 const goods=found['商品说明']||found['商品名称']||found['商品']||'';
 const BAD=/\d{1,2}:\d{2}|账单|详情|支付成功|交易成功|已完成|已收款|全部|<|返回|当前状态|订单/;let top='';
 {const ai=L.findIndex(l=>/^[-−+]\s*[¥￥]?\s*\d/.test(l.replace(/,/g,'')));if(ai>0){for(let j=ai-1;j>=0;j--)if(!BAD.test(L[j])){top=L[j];break}}
  if(!top)top=L.find(l=>!BAD.test(l)&&!/\d/.test(l)&&!LBL.test(l)&&!ML.test(l))||''}
 if(!mer&&false){const ai=L.findIndex(l=>/^[-−+]\s*[¥￥]?\s*\d/.test(l.replace(/,/g,'')));if(ai>0){for(let j=ai-1;j>=0;j--)if(!/\d{1,2}:\d{2}|账单详情|交易详情|订单详情|支付成功|全部账单|<|返回/.test(L[j])){mer=L[j];break}}}
 let ts=null,m=text.match(/(\d{4})\s*[年\-\/.]\s*(\d{1,2})\s*[月\-\/.]\s*(\d{1,2})\s*日?\s*(\d{1,2}):(\d{2})/);
 if(m)ts=+new Date(+m[1],+m[2]-1,+m[3],+m[4],+m[5]);
 const t=sign=='+'||/已收款|收款成功|转入|收入|退款成功|已到账/.test(text)&&!/付款|支付/.test(text.match(/(付款|支付|收款|转入|退款)/)?.[0]||'付款')?'in':'out';
 const hay=(mer+' '+goods+' '+text);let cat=guessCat(top+' '+mer+' '+goods,t,cats)||guessCat(hay,t,cats);
 if(!cat)cat=(cats[t]||[]).some(c=>c[0]=='其他')?'其他':((cats[t]||[[''] ])[0][0]);
 const note=(top||mer||goods).replace(/^[>›]\s*/,'').slice(0,30);
 return{t,amt:amt||0,cat,note,ts:ts||+now}}
G.BKParse={parseVoice,parseReceipt,normCN,cnNum,KW};
})(typeof window!='undefined'?window:globalThis);
