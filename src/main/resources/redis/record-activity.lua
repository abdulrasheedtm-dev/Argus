local RETENTION_MS=24*60*60*1000
local transactionId=ARGV[1]
local timestamp=tonumber(ARGV[2])
local transactionJson=ARGV[3]
if not timestamp or not transactionId or transactionId=="" then
    return {-1,"INVALID_ARGUMENTS"}
end
if not transactionJson or transactionJson=="" then
    return {-1,"MISSING_TRANSACTION_DETAILS"}
end
local redisTime=redis.call("TIME")
local nowMs=(tonumber(redisTime[1])*1000)+math.floor(tonumber(redisTime[2])/1000)
local cutoff=nowMs-RETENTION_MS
if timestamp<=cutoff then
    return {-1,"OUTSIDE_RETENTION_WINDOW"}
end
if timestamp > nowMs then
    return {-1,"ALLOTTED_IN_FUTURE"}
end
if redis.call("EXISTS",KEYS[1])==1 then
    return {0,"DUPLICATE"}
end
redis.call("ZREMRANGEBYSCORE",KEYS[2],"-inf",cutoff)
redis.call("ZREMRANGEBYSCORE",KEYS[3],"-inf",cutoff)
redis.call("ZREMRANGEBYSCORE",KEYS[4],"-inf",cutoff)

local expiryTimestamp=timestamp+RETENTION_MS
redis.call("SET",KEYS[1],transactionJson,"PXAT",expiryTimestamp)
redis.call("ZADD",KEYS[2],timestamp,transactionId)
redis.call("ZADD",KEYS[3],timestamp,transactionId)
redis.call("ZADD",KEYS[4],timestamp,transactionId)

redis.call("PEXPIRE",KEYS[2],RETENTION_MS)
redis.call("PEXPIRE",KEYS[3],RETENTION_MS)
redis.call("PEXPIRE",KEYS[4],RETENTION_MS)


return {1,"RECORDED"}
