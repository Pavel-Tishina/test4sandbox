import axios from 'axios';

const api = axios.create({
    baseURL: 'http://localhost:8080/rest/api/employee',
    headers: { Accept: '*/*' },
});

class EmployeeService {

    putEmployee(body) {
        return api.put('', body);
    }

    postEmployee(body) {
        return api.post('', body);
    }

    delEmployeeById(id) {
        return api.delete('', { params: { id } });
    }

    getEmployeePage(p, lim) {
        return api.get('/page', { params: { p, lim } });
    }

    getTotal() {
        return api.get('/total');
    }

    getPossibleSupervisors(id) {
        return api.get('/supervisors', { params: { id: id ?? '' } });
    }
}

export default new EmployeeService();
