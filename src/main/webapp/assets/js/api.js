/* ==========================================================================
   绩枢 · 接口封装
   --------------------------------------------------------------------------
   所有页面统一通过 window.API 访问后端，不再各写一份 fetch。
   收口的四件事：
     1. 统一拼查询串、统一序列化 JSON 请求体
     2. 401 直接回登录页（会话过期时页面上的数据本来就无效了）
     3. 403 PWD_CHANGE_REQUIRED 跳账号设置（首次登录未改密）
     4. 把 { success, message, data } 拆开，业务代码只拿 data，失败抛 Error

   失败一律抛 Error 并带 .code，页面用 .message 显示即可，不要去匹配中文文案——
   文案改一次，所有判断都会失效。
   ========================================================================== */

(function () {
  'use strict';

  var BASE = 'api/';

  function apiError(message, code, data) {
    var err = new Error(message);
    err.code = code || 'API_ERROR';
    // 明细也一并带出去：逐行校验不通过时，页面要按行渲染"谁、填了多少、为什么不行"
    err.data = data;
    return err;
  }

  function toQuery(params) {
    if (!params) return '';
    var parts = [];
    Object.keys(params).forEach(function (key) {
      var value = params[key];
      if (value === undefined || value === null || value === '') return;
      parts.push(encodeURIComponent(key) + '=' + encodeURIComponent(value));
    });
    return parts.length ? '?' + parts.join('&') : '';
  }

  function request(method, path, body) {
    var options = {
      method: method,
      headers: { 'Accept': 'application/json' },
      credentials: 'same-origin'
    };
    if (body !== undefined) {
      options.headers['Content-Type'] = 'application/json';
      options.body = JSON.stringify(body);
    }

    var reading = method === 'GET';
    var uncertain = '提交结果尚未确认，请先查看最新状态，核实后再决定是否重试。';
    if (window.AbortSignal && AbortSignal.timeout) options.signal = AbortSignal.timeout(45000);
    return fetch(BASE + path, options).then(function (res) {

      // 未登录或会话已失效：留在原页面没有任何意义，直接回登录页
      if (res.status === 401) {
        window.location.href = 'index.html';
        throw apiError('登录已过期，请重新登录', 'UNAUTHORIZED');
      }

      return res.json().then(function (payload) {
        // 首次登录未改密：后端对所有接口都回这个码，前端只在这里统一拦截
        if (payload && payload.code === 'PWD_CHANGE_REQUIRED') {
          window.location.href = 'account.html';
          throw apiError(payload.message, payload.code);
        }
        if (!res.ok || !payload || payload.success !== true) {
          var detail = payload && payload.message;
          if (res.status >= 500 || res.status === 408 || /SQLException|SQLSTATE|java[.](lang|sql)|jdbc:|select .+ from |Exception:|at com[.]/i.test(detail)) {
            detail = reading ? '服务暂时不可用，请稍后重新加载。' : uncertain;
          }
          var failure = apiError(
            detail || (res.status === 403 ? '当前账号无权访问此内容。' : '请求失败（HTTP ' + res.status + '）'),
            payload && payload.code,
            payload && payload.data
          );
          failure.status = res.status;
          throw failure;
        }
        return payload.data;
      }, function () {
        // 响应不是 JSON：多半是容器直接回了错误页（500、404 或部署路径不对）
        throw apiError(reading ? '服务响应异常，请稍后重新加载。' : uncertain, 'BAD_RESPONSE');
      });

    }, function () {
      // fetch 本身失败：后端没起、断网、跨域被拒
      throw apiError(reading ? '连接中断或超时，请检查网络后重新加载。' : uncertain, 'NETWORK');
    });
  }

  window.API = {
    get: function (path, params) {
      return request('GET', path + toQuery(params));
    },
    post: function (path, body) {
      return request('POST', path, body === undefined ? {} : body);
    },
    put: function (path, body) {
      return request('PUT', path, body === undefined ? {} : body);
    },
    del: function (path, body) {
      return request('DELETE', path, body);
    }
  };
})();
