ARG REDIS_VERSION=7.4.12
ARG REDIS_BUILD_VERSION=7.2.3

FROM redis:${REDIS_BUILD_VERSION} AS build

ARG REDIS_ROARING_VERSION=v1.7.5
ARG REDISBLOOM_VERSION=v2.8.24

RUN apt-get update \
    && apt-get install -y --no-install-recommends ca-certificates cmake gcc g++ git make python3 \
    && rm -rf /var/lib/apt/lists/*

RUN git clone --depth 1 --branch "${REDIS_ROARING_VERSION}" --recurse-submodules \
        https://github.com/aviggiano/redis-roaring.git /src/redis-roaring \
    && cd /src/redis-roaring/src \
    && ../deps/CRoaring/amalgamation.sh

# Redis 7.2 has no custom ACL categories; keep the roaring commands in the
# built-in read/write categories so the module can load on this Redis version.
RUN sed -i -E 's/acl " roaring(64)?"/acl/g' \
        /src/redis-roaring/src/redis-roaring.c \
        /src/redis-roaring/src/r_32.c \
        /src/redis-roaring/src/r_64.c

RUN cmake -S /src/redis-roaring -B /src/redis-roaring/build \
        -DUSE_REDIS_ALLOCATOR=ON -DDISABLE_TESTS=ON -DBUILD_SHARED_LIBS=OFF \
    && cmake --build /src/redis-roaring/build --target redis-roaring --parallel 2

RUN git clone --depth 1 --branch "${REDISBLOOM_VERSION}" \
        --recurse-submodules https://github.com/RedisBloom/RedisBloom.git /src/redisbloom \
    && make -C /src/redisbloom ROOT=/src/redisbloom MK=/src/redisbloom/deps/readies/mk \
        SO_LD_FLAGS="-shared -fPIC"

FROM redis:${REDIS_VERSION}

COPY --from=build /src/redis-roaring/build/libredis-roaring.so /usr/local/lib/libredis-roaring.so
COPY --from=build /src/redisbloom/bin/linux-x64-release/redisbloom.so /usr/local/lib/redisbloom.so

