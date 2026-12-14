import json,subprocess,uuid,io,hashlib,pymysql,requests
from pathlib import Path
from minio import Minio
from PIL import Image
def env(name):
 return dict(x.split('=',1) for x in json.loads(subprocess.check_output(['docker','inspect','xiaohongshu-'+name]))[0]['Config']['Env'])
e=env('minio')
m=Minio('127.0.0.1:19000',access_key=e['MINIO_ROOT_USER'],secret_key=e['MINIO_ROOT_PASSWORD'],secure=False)
db=pymysql.connect(host='127.0.0.1',port=13306,user='root',password=env('mysql8')['MYSQL_ROOT_PASSWORD'],database='xiaohongshu_auth',charset='utf8mb4')
c=db.cursor()
rows=json.loads(Path('batch.json').read_text(encoding='utf8'))['rows']
def uid(s): return str(uuid.uuid5(uuid.NAMESPACE_URL,s))
queries=[]
for i,n in enumerate(rows):
 url='https://www.xiaohongshu.com/explore/'+n['id']
 n['url']=url
 n['nid']=2131286634044360539+i
 n['uuid']=uid(url)
 n['uris']=[]
 for f in n['files']:
  data=Path(f).read_bytes()
  Image.open(io.BytesIO(data)).verify()
  key=uid(hashlib.sha256(data).hexdigest())
  m.put_object('xiaohongshu','media/'+key,io.BytesIO(data),len(data),content_type='image/webp')
  assert m.stat_object('xiaohongshu','media/'+key).size==len(data)
  n['uris'].append('/api/media/'+key)
  Path(key+'.webp').write_bytes(data)
 h=n['body'].encode().hex()
 queries.append("INSERT INTO xiaohongshu_kv.note_content (id,content) VALUES (%s,blobAsText(0x%s));"%(n['uuid'],h))
 queries.append("SELECT textAsBlob(content) FROM xiaohongshu_kv.note_content WHERE id=%s;"%n['uuid'])
print('MinIO',sum(len(n['uris']) for n in rows),flush=True)
out=subprocess.check_output(['docker','exec','-i','xiaohongshu-cassandra','cqlsh','--no-color'],input=('\n'.join(queries)+'\n').encode()).decode()
assert all(n['body'].encode().hex() in out for n in rows),out[:100]
print('Cassandra OK',flush=True)
for i,n in enumerate(rows):
 c.execute('select id from t_note where content_uuid=%s',(n['uuid'],))
 if c.fetchone():continue
 c.execute('insert into t_user(xiaohongshu_id,nickname,phone,introduction) values(%s,%s,%s,%s)',('xhs'+n['id'][:16],n['author'],'0001213000'+str(i),'公开笔记本地存档 · '+n['url']))
 user=c.lastrowid
 c.execute('insert into t_user_count(user_id,note_total) values(%s,1)',(user,))
 c.execute('insert into t_note(id,title,creator_id,topic_id,topic_name,img_uris,status,visible,type,is_content_empty,content_uuid) select %s,%s,%s,id,name,%s,1,0,0,0,%s from t_topic where id=%s',(n['nid'],n['title'],user,','.join(n['uris']),n['uuid'],5 if i==0 else 6))
 assert c.rowcount==1
db.commit()
Path('imported.json').write_text(json.dumps(rows,ensure_ascii=False,indent=2),encoding='utf8')
print('committed')
for n in rows:
 c.execute('select n.title,u.nickname,n.img_uris from t_note n join t_user u on n.creator_id=u.id where n.content_uuid=%s and n.status=1 and n.visible=0',(n['uuid'],))
 assert c.fetchone()==(n['title'],n['author'],','.join(n['uris']))
 print(n['title'],n['nid'])
