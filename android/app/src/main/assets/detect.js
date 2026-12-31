// Palpite pelo formato do código. Depois da consulta vale o que a API informar.
function detect(code){
  const c=String(code||'').replace(/\s/g,'').toUpperCase();
  const rules=[
    [/^[A-Z]{2}\d{9}BR$/,'Correios'],
    [/^(LP\d{12,}|CNBR\d+|CAINIAO\w+)$/,'AliExpress/Cainiao'],
    [/^[A-Z]{2}\d{9}[A-Z]{2}$/,'Correios (internacional)'],
    [/^BR\d{9,}[A-Z0-9]*$/,'Shopee SPX'],
    [/^TX[A-Z0-9]{8,}$/,'Total Express'],
    [/^AJ[A-Z0-9]{8,}$/,'Anjun'],
    [/^(888|999)\d{12}$/,'J&T Express'],
    [/^\d{14}$/,'Jadlog'],
  ];
  return rules.find(([r])=>r.test(c))?.[1]||'';
}
const toNumber=v=>{const t=String(v||'').replace(/[^\d.,]/g,'');return Number(t.includes(',')?t.replace(/\./g,'').replace(',','.'):/^\d{1,3}(\.\d{3})+$/.test(t)?t.replace(/\./g,''):t)||0};
const brl=n=>'R$ '+n.toFixed(2).replace('.',',').replace(/\B(?=(\d{3})+(?!\d))/g,'.');
const when=t=>{const d=new Date(t);return isNaN(d)?'':d.toLocaleString('pt-BR',{dateStyle:'short',timeStyle:'short'})};
const place=l=>!l?'':typeof l==='string'?l:[l.facility,[l.city,l.state].filter(Boolean).join('/')].filter(Boolean).join(', ');
const shareText=i=>[i.name+' ('+i.store+')',i.code&&'Rastreio: '+i.code,i.events?.length&&'Último: '+[...i.events].sort((a,b)=>String(b.timestamp).localeCompare(String(a.timestamp)))[0].description].filter(Boolean).join('\n');
// Aceita o texto inteiro que as lojas mandam ao compartilhar, ou o link sem https://
const findLink=v=>{const t=String(v||'').trim();return t.match(/https:\/\/\S+/)?.[0]||(/^(www\.)?[\w-]+(\.[\w-]+)+(\/\S*)?$/.test(t)?'https://'+t:'')};
