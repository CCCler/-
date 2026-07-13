package com.hd.lab.teaching.service;

import com.hd.lab.security.LoginUser;
import com.hd.lab.teaching.dto.TeachingStatisticsQueryDTO;
import com.hd.lab.teaching.mapper.TeachingStatisticsMapper;
import com.hd.lab.teaching.vo.StatisticsSeriesVO;
import com.hd.lab.teaching.vo.TeachingStatisticsVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class TeachingStatisticsService {
    private final TeachingStatisticsMapper mapper;
    public TeachingStatisticsService(TeachingStatisticsMapper mapper) { this.mapper = mapper; }

    public TeachingStatisticsVO overview(TeachingStatisticsQueryDTO query, LoginUser user) {
        String scope = scope(user);
        List<StatisticsSeriesVO> tasks = taskSeries(query,user,scope), submissions = submissionSeries(query,user,scope), scores = scoreSeries(query,user,scope), processes = processSeries(query,user,scope), resources = resourceSeries(query,user,scope);
        long taskTotal = total(tasks), submissionTotal = total(submissions), reviewed = value(submissions,"reviewed");
        long processTotal = total(processes), completed = value(processes,"completed");
        Map<String,Object> metrics = new LinkedHashMap<>();
        metrics.put("taskCount", taskTotal); metrics.put("submissionCount", submissionTotal);
        metrics.put("pendingReviewCount", Math.max(0, submissionTotal-reviewed));
        metrics.put("submissionRate", taskTotal == 0 ? 0 : round(submissionTotal * 100d / taskTotal));
        metrics.put("processCompletionRate", processTotal == 0 ? 0 : round(completed * 100d / processTotal));
        metrics.put("averageScore", averageScore(query,user,scope));
        metrics.put("resourceUsageCount", total(resources));
        return new TeachingStatisticsVO(scope,metrics,concat(tasks,submissions,processes),filters(query));
    }

    public TeachingStatisticsVO tasks(TeachingStatisticsQueryDTO q,LoginUser u){String s=scope(u);List<StatisticsSeriesVO> v=taskSeries(q,u,s);long n=total(v),done=value(v,"closed")+value(v,"archived");Map<String,Object> m=new LinkedHashMap<>();m.put("taskCount",n);m.put("completedTaskCount",done);m.put("completionRate",n==0?0:round(done*100d/n));m.put("submissionRate",submissionRate(q,u,s,n));return new TeachingStatisticsVO(s,m,v,filters(q));}
    public TeachingStatisticsVO submissions(TeachingStatisticsQueryDTO q,LoginUser u){String s=scope(u);List<StatisticsSeriesVO> v=submissionSeries(q,u,s);Map<String,Object> m=new LinkedHashMap<>();m.put("submissionCount",total(v));m.put("lateCount",value(v,"late_submitted"));m.put("returnCount",value(v,"returned"));return new TeachingStatisticsVO(s,m,v,filters(q));}
    public TeachingStatisticsVO scores(TeachingStatisticsQueryDTO q,LoginUser u){String s=scope(u);List<StatisticsSeriesVO> values="manager".equals(s)?List.of():scoreSeries(q,u,s);Map<String,Object> metrics=new LinkedHashMap<>();long n=total(values),excellent=value(values,"90-100"),pass=n-value(values,"0-59")-value(values,"ungraded");metrics.put("gradedCount",n-value(values,"ungraded"));metrics.put("averageScore",averageScore(q,u,s));metrics.put("excellentRate",n==0?0:round(excellent*100d/n));metrics.put("passRate",n==0?0:round(pass*100d/n));metrics.put("highestScore",scoreExtreme(q,u,s,true));metrics.put("lowestScore",scoreExtreme(q,u,s,false));return new TeachingStatisticsVO(s,metrics,values,filters(q));}
    public TeachingStatisticsVO processes(TeachingStatisticsQueryDTO q,LoginUser u){String s=scope(u);List<StatisticsSeriesVO> v=processSeries(q,u,s);long started=total(v)-value(v,"not_started")-value(v,"planned"),completed=value(v,"completed");Map<String,Object> m=new LinkedHashMap<>();m.put("processCount",total(v));m.put("startedCount",started);m.put("completedCount",completed);m.put("completionRate",started==0?0:round(completed*100d/started));m.put("averageDurationMinutes",0);m.put("attendanceRate",started==0?0:100);m.put("equipmentUsageCount",total(resourceSeries(q,u,s).stream().filter(x->x.label().startsWith("equipment:")).toList()));return new TeachingStatisticsVO(s,m,v,filters(q));}
    public TeachingStatisticsVO resources(TeachingStatisticsQueryDTO q,LoginUser u){String s=scope(u);List<StatisticsSeriesVO> v=resourceSeries(q,u,s);Map<String,Object> m=new LinkedHashMap<>();m.put("roomReservationCount",total(v.stream().filter(x->x.label().startsWith("room:")).toList()));m.put("equipmentUsageCount",total(v.stream().filter(x->x.label().startsWith("equipment:")).toList()));m.put("usageDurationMinutes",0);return new TeachingStatisticsVO(s,m,v,filters(q));}

    private TeachingStatisticsVO result(String scope,String key,List<StatisticsSeriesVO> series,TeachingStatisticsQueryDTO q){return new TeachingStatisticsVO(scope,Map.of(key,total(series)),series,filters(q));}
    private List<StatisticsSeriesVO> taskSeries(TeachingStatisticsQueryDTO q,LoginUser u,String s){return series("taskStatus",mapper.tasks(s,u.getUserId(),q.courseId(),q.classId(),q.taskId(),q.teacherId(),q.roomId(),q.startTime(),q.endTime()));}
    private List<StatisticsSeriesVO> submissionSeries(TeachingStatisticsQueryDTO q,LoginUser u,String s){return series("submissionStatus",mapper.submissions(s,u.getUserId(),q.courseId(),q.classId(),q.taskId(),q.teacherId(),q.roomId(),q.startTime(),q.endTime()));}
    private List<StatisticsSeriesVO> scoreSeries(TeachingStatisticsQueryDTO q,LoginUser u,String s){if("manager".equals(s))return List.of();return series("scoreDistribution",mapper.scores(s,u.getUserId(),q.courseId(),q.taskId(),q.teacherId(),q.startTime(),q.endTime()));}
    private List<StatisticsSeriesVO> processSeries(TeachingStatisticsQueryDTO q,LoginUser u,String s){return series("processStatus",mapper.processes(s,u.getUserId(),q.courseId(),q.classId(),q.taskId(),q.teacherId(),q.roomId(),q.startTime(),q.endTime()));}
    private List<StatisticsSeriesVO> resourceSeries(TeachingStatisticsQueryDTO q,LoginUser u,String s){return series("resourceUsage",mapper.resources(s,u.getUserId(),q.courseId(),q.taskId(),q.teacherId(),q.roomId(),q.equipmentId(),q.startTime(),q.endTime()));}
    private List<StatisticsSeriesVO> series(String dimension,List<Map<String,Object>> rows){return rows.stream().map(r->new StatisticsSeriesVO(dimension,String.valueOf(r.get("label")),number(r.get("value")))).toList();}
    private double averageScore(TeachingStatisticsQueryDTO q,LoginUser u,String s){if("manager".equals(s))return 0;List<Map<String,Object>> rows=mapper.scores(s,u.getUserId(),q.courseId(),q.taskId(),q.teacherId(),q.startTime(),q.endTime());double sum=0,count=0;for(Map<String,Object> row:rows){double n=number(row.get("value"));sum+=number(row.get("average"))*n;count+=n;}return count==0?0:round(sum/count);}
    private List<StatisticsSeriesVO> concat(List<StatisticsSeriesVO>... groups){return java.util.Arrays.stream(groups).flatMap(List::stream).toList();}
    private long total(List<StatisticsSeriesVO> series){return Math.round(series.stream().mapToDouble(StatisticsSeriesVO::value).sum());}
    private long value(List<StatisticsSeriesVO> series,String label){return Math.round(series.stream().filter(v->label.equals(v.label())).mapToDouble(StatisticsSeriesVO::value).sum());}
    private double number(Object value){if(value instanceof Number n)return n.doubleValue();if(value instanceof BigDecimal n)return n.doubleValue();return value==null?0:Double.parseDouble(value.toString());}
    private double round(double value){return Math.round(value*10d)/10d;}
    private double submissionRate(TeachingStatisticsQueryDTO q,LoginUser u,String s,long taskCount){if(taskCount==0)return 0;return round(total(submissionSeries(q,u,s))*100d/taskCount);}
    private double scoreExtreme(TeachingStatisticsQueryDTO q,LoginUser u,String s,boolean max){if("manager".equals(s))return 0;return mapper.scores(s,u.getUserId(),q.courseId(),q.taskId(),q.teacherId(),q.startTime(),q.endTime()).stream().mapToDouble(row->number(row.get(max?"highest":"lowest"))).filter(value->value>0).reduce(max?Math::max:Math::min).orElse(0);}
    private String scope(LoginUser user){if(user.getRoles().contains("ROLE_ADMIN")||"admin".equals(user.getUserType()))return "all";if(user.getRoles().contains("ROLE_TEACHER")||"teacher".equals(user.getUserType()))return "teacher";if(user.getRoles().contains("ROLE_STUDENT")||"student".equals(user.getUserType()))return "student";return "manager";}
    private Map<String,Object> filters(TeachingStatisticsQueryDTO q){Map<String,Object> result=new LinkedHashMap<>();put(result,"courseId",q.courseId());put(result,"classId",q.classId());put(result,"taskId",q.taskId());put(result,"teacherId",q.teacherId());put(result,"roomId",q.roomId());put(result,"equipmentId",q.equipmentId());put(result,"startTime",q.startTime());put(result,"endTime",q.endTime());return result;}
    private void put(Map<String,Object> map,String key,Object value){if(value!=null)map.put(key,value);}
}
