"""Local Docker stack only. Requires pymysql, bcrypt, redis, requests."""
import secrets, subprocess, time
import bcrypt, pymysql, redis, requests


def local_password(container, name):
    return subprocess.check_output(["docker", "exec", "xiaohongshu-" + container,
                                    "printenv", name], text=True).strip()


db = pymysql.connect(host="127.0.0.1", port=13306, user="root",
                     password=local_password("mysql8", "MYSQL_ROOT_PASSWORD"),
                     database="xiaohongshu_auth", autocommit=True)
cache = redis.Redis(password=local_password("redis", "REDIS_PASSWORD"), decode_responses=True)
http = requests.Session()
http.trust_env = False


def sql(query, args=()):
    with db.cursor() as cur:
        cur.execute(query, args)
        return cur.fetchone() if cur.description else cur.lastrowid


def api(path, body=None, method="POST", port=8081):
    prefix = "/api" if port == 8081 else ""
    response = http.request(method, f"http://127.0.0.1:{port}{prefix}/{path}", json=body, timeout=10)
    result = response.json()
    if not result.get("success"):
        raise RuntimeError((path, response.status_code, result.get("errorCode"), result.get("message"), result.get("errorMessage")))
    return result.get("data")


def user():
    phone = "139" + str(secrets.randbelow(10**8)).zfill(8)
    password = secrets.token_hex(10) + "Aa1"
    uid = sql("insert into t_user(xiaohongshu_id,nickname,phone,password) values(%s,%s,%s,%s)",
              ("it"+phone, "consistency-test", phone, bcrypt.hashpw(password.encode(), bcrypt.gensalt(prefix=b"2a"))))
    ids.append(uid)
    sql("insert into t_user_role_rel(user_id,role_id) select %s,id from t_role where role_key='normal_user'", (uid,))
    sql("insert into t_user_count(user_id) values(%s)", (uid,))
    return uid, phone, password


ids = []
n = 2100000000000000000 + secrets.randbelow(10**15)
try:
    db.begin()
    a, phone, password = user()
    b, _, _ = user()
    sql("insert into t_note(id,title,creator_id,is_content_empty,status) values(%s,'consistency-test',%s,1,1)", (n,b))
    db.commit()
    print(a,b,n)
    token = api("user/doLogin",dict(phone=phone,password=password))
    http.headers["Authorization"] = "Bearer " + token
    def check(target):
        end = time.monotonic()+35
        last = None
        while True:
            counts = api("count/notes/data",dict(noteIds=[n]),port=8091)[0]
            rows = sql(f"""select
                (select count(*) from t_note_like where note_id={n} and user_id={a}),
                (select count(*) from t_note_collection where note_id={n} and user_id={a} and status=0),
                (select count(*) from t_comment where note_id={n} and user_id={a}),
                (select count(*) from t_following where user_id={a} and following_user_id={b}),
                (select count(*) from t_follower where user_id={b} and follower_user_id={a}),
                (select following_total from t_user_count where user_id={a}),
                (select fans_total from t_user_count where user_id={b}),
                coalesce((select like_total from t_note_like_count where note_id={n}),0)""")
            comments = api("comment/list",dict(noteId=n,pageNo=1)) or []
            state = dict(mysql=rows, counts=tuple(int(counts[k]) for k in ("likeTotal","collectTotal","commentTotal")),
                         comments=len(comments), followed=api(f"users/{b}/follow-status",method="GET")["followed"],
                         redis=(cache.get(f"count:note:like:{n}"),cache.hget(f"count:note:{n}","collectTotal"),
                                cache.hget(f"count:note:{n}","commentTotal"),cache.hget(f"count:user:{a}","followingTotal"),
                                cache.hget(f"count:user:{b}","fansTotal")))
            if state!=last:
                print(target,state)
                last=state
            if rows==(target,)*8 and state["counts"]==(target,)*3 and len(comments)==target and state["followed"]==bool(target) and all(int(x or 0)==target for x in state["redis"]):
                return True
            if time.monotonic()>end:
                return False
            time.sleep(1)

    def change(active):
        for path, body, method in [
            ("note/like" if active else "note/unlike",dict(id=n),"POST"),
            (f"posts/{n}/collect",None,"POST" if active else "DELETE"),
            ("relation/follow" if active else "relation/unfollow",dict(followUserId=b) if active else dict(unfollowUserId=b),"POST")]:
            for i in range(2):
                try:
                    print(path,api(path,body,method))
                except RuntimeError as e:
                    print(e)
        if active:
            print("comment",api("comment/publish",dict(noteId=n,content="accept-"+str(n))))
        else:
            row=sql("select id from t_comment where note_id=%s and user_id=%s",(n,a))
            if row:
                print("delete",api("comment/delete",dict(commentId=row[0])))

    if not check(0):
        raise RuntimeError("baseline")
    try:
        change(True)
        added=check(1)
    finally:
        change(False)
        removed=check(0)
    if not (added and removed):
        raise RuntimeError("consistency failed")
finally:
    db.rollback()
    if len(ids)==2:
        db.begin()
        for table in ("t_note_like","t_note_like_count","t_note_collection"):
            sql(f"delete from {table} where note_id=%s",(n,))
        for table in ("t_notification","t_notification_outbox"):
            sql(f"delete from {table} where recipient_id=%s",(ids[1],))
        sql("delete from t_following where user_id=%s and following_user_id=%s",tuple(ids))
        sql("delete from t_follower where follower_user_id=%s and user_id=%s",tuple(ids))
        sql("delete from t_note where id=%s and creator_id=%s",(n,ids[1]))
        for table, col in [("t_user_role_rel","user_id"),("t_user_count","user_id"),("t_user","id")]:
            sql(f"delete from {table} where {col} in (%s,%s)", tuple(ids))
        db.commit()
